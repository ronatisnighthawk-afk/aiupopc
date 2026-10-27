package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.portal.domain.PortalMessage;
import org.dromara.portal.domain.PortalSmsLog;
import org.dromara.portal.mapper.PortalNewapiAccountMapper;
import org.dromara.portal.mapper.PortalSmsLogMapper;
import org.dromara.sms4j.api.entity.SmsResponse;
import org.dromara.sms4j.core.factory.SmsFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 通知短信（路线图第二步 2B）：只给审核结果发（入驻 / 加入申请、学生认证、算力申请，portal.notify.sms.kinds 可调），
 * 一条站内消息最多一条短信，每条都写发送记录（portal_sms_log）。
 * <ul>
 *   <li>空跑：短信服务没配（portal.sms.mock）或这条用途的模板号没配时，只写记录（状态「空跑」），不发；</li>
 *   <li>真实发送：阿里云通知模板 portal.notify.sms.approved-template / rejected-template，签名与验证码共用。</li>
 * </ul>
 * 没绑手机号的不发；测试号码（portal.notify.sms.test-prefixes，默认 138000000 开头）永远不发，回归测试因此不会真发短信。
 * 发送在业务事务提交后异步进行；同一手机号 1 分钟内已发过短信（短信框架的全局限制）时约 70 秒后重发，
 * 其他失败由每小时的钱包任务重试，最多 3 次。
 */
@Slf4j
@Service
public class PortalNotifySmsService {

    public static final String APPROVED = "approved";
    public static final String REJECTED = "rejected";
    public static final String TEST_EVENT = "sms_test";

    private static final int MAX_TRY = 3;
    private static final long BUSY_RETRY_SECONDS = 70;
    private static final Pattern BIZ_ID = Pattern.compile("\"?BizId\"?\\s*[:=]\\s*\"?([0-9A-Za-z^_-]+)");
    private static final Pattern PHONE = Pattern.compile("^1\\d{10}$");

    private final PortalSmsLogMapper logMapper;
    private final PortalNewapiAccountMapper accountMapper;
    private final ScheduledExecutorService executor;
    private final boolean smsMock;
    private final String blend;
    private final Map<String, String> templates;
    private final Set<String> kinds;
    private final List<String> testPrefixes;

    public PortalNotifySmsService(PortalSmsLogMapper logMapper,
                                  PortalNewapiAccountMapper accountMapper,
                                  @Qualifier("scheduledExecutorService") ScheduledExecutorService executor,
                                  @Value("${portal.sms.mock:true}") boolean smsMock,
                                  @Value("${portal.sms.blend:config1}") String blend,
                                  @Value("${portal.notify.sms.approved-template:}") String approvedTemplate,
                                  @Value("${portal.notify.sms.rejected-template:}") String rejectedTemplate,
                                  @Value("${portal.notify.sms.kinds:settle,student,compute}") String kinds,
                                  @Value("${portal.notify.sms.test-prefixes:138000000}") String testPrefixes) {
        this.logMapper = logMapper;
        this.accountMapper = accountMapper;
        this.executor = executor;
        this.smsMock = smsMock;
        this.blend = blend;
        Map<String, String> map = new LinkedHashMap<>();
        map.put(APPROVED, StringUtils.trimToEmpty(approvedTemplate));
        map.put(REJECTED, StringUtils.trimToEmpty(rejectedTemplate));
        this.templates = map;
        this.kinds = split(kinds).stream().collect(Collectors.toUnmodifiableSet());
        this.testPrefixes = split(testPrefixes);
    }

    /**
     * 这一类申请的审核结果要不要发短信（settle 入驻 / 加入申请，student 学生认证，compute 算力申请）
     */
    public boolean enabledFor(String kind) {
        return kind != null && kinds.contains(kind);
    }

    /**
     * 给一条站内消息记一条待发送的短信（和消息在同一个事务里），事务提交后异步发送
     */
    public void enqueue(PortalMessage message, String templateKey, Map<String, String> params) {
        Map<String, Object> brief = accountMapper.selectUserBrief(message.getUserId());
        PortalSmsLog row = newRow(message.getUserId(), brief == null ? null : Objects.toString(brief.get("phoneNumber"), null),
            message.getEvent(), templateKey, params);
        row.setMessageId(message.getMessageId());
        logMapper.insert(row);
        Long logId = row.getLogId();
        afterCommit(() -> schedule(logId, 0));
    }

    /**
     * 运营后台「发测试短信」：给指定手机号直接发一条审核结果模板（变量填「算力申请」），模板批下来后实测用，不写站内消息。
     * 与正式通知走同一套判断：空跑时只记录，测试号码不发
     */
    public PortalSmsLog sendTest(Long operatorId, String phone, String templateKey) {
        if (!templates.containsKey(templateKey)) {
            throw new ServiceException("模板只能是审核通过或审核未通过");
        }
        String number = StringUtils.trimToEmpty(phone);
        if (!PHONE.matcher(number).matches()) {
            throw new ServiceException("手机号格式不正确");
        }
        PortalSmsLog row = newRow(operatorId, number, TEST_EVENT, templateKey, Map.of("apply", "算力申请"));
        logMapper.insert(row);
        send(row.getLogId());
        return logMapper.selectById(row.getLogId());
    }

    /**
     * 每小时一次：重试一天内失败的（最多 3 次），以及服务重启前没来得及发的（待发送超过 2 分钟）。返回处理条数
     */
    public int retryPending() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime stale = now.minusMinutes(2);
        List<PortalSmsLog> rows = logMapper.selectList(new LambdaQueryWrapper<PortalSmsLog>()
            .select(PortalSmsLog::getLogId)
            .gt(PortalSmsLog::getCreateTime, now.minusDays(1))
            .and(w -> w.and(p -> p.eq(PortalSmsLog::getStatus, PortalSmsLog.PENDING).lt(PortalSmsLog::getCreateTime, stale)
                    .and(q -> q.isNull(PortalSmsLog::getSendTime).or().lt(PortalSmsLog::getSendTime, stale)))
                .or(f -> f.eq(PortalSmsLog::getStatus, PortalSmsLog.FAILED).lt(PortalSmsLog::getTryCount, MAX_TRY)))
            .orderByAsc(PortalSmsLog::getCreateTime)
            .last("limit 200"));
        rows.forEach(row -> send(row.getLogId()));
        return rows.size();
    }

    /**
     * 现在是空跑还是真实发送（运营后台页面顶部展示）
     */
    public Map<String, Object> config() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("smsService", !smsMock);
        data.put("approvedTemplate", templates.get(APPROVED));
        data.put("rejectedTemplate", templates.get(REJECTED));
        data.put("dryRun", smsMock || templates.values().stream().anyMatch(StringUtils::isBlank));
        data.put("kinds", kinds.stream().sorted().toList());
        data.put("testPrefixes", testPrefixes);
        return data;
    }

    /**
     * 发一条（只发待发送和失败的）。先按「尝试次数」抢到这一次（同时记为待发送、写上发送时间，每小时任务就不会再拿它），
     * 避免定时重试和延后重发同时发出两条
     */
    void send(Long logId) {
        PortalSmsLog row = logMapper.selectById(logId);
        if (row == null || !(PortalSmsLog.PENDING.equals(row.getStatus()) || PortalSmsLog.FAILED.equals(row.getStatus()))) {
            return;
        }
        int tries = row.getTryCount() == null ? 0 : row.getTryCount();
        if (tries >= MAX_TRY) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        int claimed = logMapper.update(null, new LambdaUpdateWrapper<PortalSmsLog>()
            .set(PortalSmsLog::getTryCount, tries + 1)
            .set(PortalSmsLog::getSendTime, now)
            .set(PortalSmsLog::getStatus, PortalSmsLog.PENDING)
            .eq(PortalSmsLog::getLogId, logId)
            .eq(PortalSmsLog::getTryCount, tries)
            .in(PortalSmsLog::getStatus, PortalSmsLog.PENDING, PortalSmsLog.FAILED));
        if (claimed == 0) {
            return;
        }
        String phone = StringUtils.trimToNull(row.getPhone());
        String templateId = templates.get(row.getTemplateKey());
        String status;
        String bizId = null;
        String error = null;
        boolean busy = false;
        if (phone == null) {
            status = PortalSmsLog.NO_PHONE;
        } else if (smsMock || StringUtils.isBlank(templateId)) {
            // 模板批下来之前：只记录，不发
            status = PortalSmsLog.DRY_RUN;
            templateId = null;
            log.info("[通知短信空跑] {} {} 模板用途 {} 变量 {}", mask(phone), row.getEvent(), row.getTemplateKey(), row.getParams());
        } else if (isTestPhone(phone)) {
            status = PortalSmsLog.TEST_PHONE;
            templateId = null;
        } else {
            try {
                SmsResponse resp = SmsFactory.getSmsBlend(blend).sendMessage(phone, templateId, params(row.getParams()));
                if (resp != null && resp.isSuccess()) {
                    status = PortalSmsLog.SUBMITTED;
                    bizId = bizIdOf(resp.getData());
                    log.info("通知短信已提交 {} {} 模板 {} BizId {}", mask(phone), row.getEvent(), templateId, bizId);
                } else {
                    status = PortalSmsLog.FAILED;
                    error = resp == null ? "短信服务没有返回结果" : String.valueOf(resp.getData());
                }
            } catch (Exception e) {
                status = PortalSmsLog.FAILED;
                error = e.getMessage();
                // 短信框架的全局限制：同一手机号 1 分钟 1 条（验证码和通知共用）
                busy = error != null && error.contains("too often");
            }
            if (error != null) {
                log.warn("通知短信发送失败 {} {}（第 {} 次）：{}", mask(phone), row.getEvent(), tries + 1, error);
            }
        }
        PortalSmsLog update = new PortalSmsLog();
        update.setLogId(logId);
        update.setStatus(status);
        update.setTemplateId(templateId == null ? "" : templateId);
        update.setBizId(bizId == null ? "" : bizId);
        update.setErrorMsg(error == null ? "" : StringUtils.substring(error, 0, 500));
        logMapper.updateById(update);
        if (busy && tries + 1 < MAX_TRY) {
            schedule(logId, BUSY_RETRY_SECONDS);
        }
    }

    private PortalSmsLog newRow(Long userId, String phone, String event, String templateKey, Map<String, String> params) {
        PortalSmsLog row = new PortalSmsLog();
        row.setUserId(userId);
        row.setPhone(StringUtils.trimToNull(phone));
        row.setEvent(event);
        row.setTemplateKey(templateKey);
        row.setParams(JsonUtils.toJsonString(params));
        row.setStatus(PortalSmsLog.PENDING);
        row.setTryCount(0);
        row.setCreateTime(LocalDateTime.now());
        return row;
    }

    private void schedule(Long logId, long delaySeconds) {
        try {
            executor.schedule(() -> {
                try {
                    send(logId);
                } catch (Exception e) {
                    log.warn("通知短信 {} 发送出错，每小时任务会重试：{}", logId, e.getMessage());
                }
            }, delaySeconds, TimeUnit.SECONDS);
        } catch (RejectedExecutionException e) {
            log.warn("通知短信 {} 没排上发送队列，每小时任务会补发", logId);
        }
    }

    private boolean isTestPhone(String phone) {
        return testPrefixes.stream().anyMatch(phone::startsWith);
    }

    private static LinkedHashMap<String, String> params(String json) {
        LinkedHashMap<String, String> out = new LinkedHashMap<>();
        if (StringUtils.isNotBlank(json)) {
            JsonUtils.parseMap(json).forEach((key, value) -> out.put(key, Objects.toString(value, "")));
        }
        return out;
    }

    private static String bizIdOf(Object data) {
        Matcher m = BIZ_ID.matcher(String.valueOf(data));
        return m.find() ? m.group(1) : null;
    }

    private static void afterCommit(Runnable task) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    private static List<String> split(String text) {
        return Arrays.stream(StringUtils.trimToEmpty(text).split(",")).map(String::trim).filter(StringUtils::isNotBlank).toList();
    }

    static String mask(String phone) {
        return phone == null || phone.length() < 7 ? phone : phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

}
