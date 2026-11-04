package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.portal.domain.PortalVoucher;
import org.dromara.portal.domain.PortalVoucherBatch;
import org.dromara.portal.domain.PortalVoucherRule;
import org.dromara.portal.domain.bo.PortalVoucherBatchBo;
import org.dromara.portal.domain.bo.PortalVoucherBo;
import org.dromara.portal.domain.bo.PortalVoucherRuleBo;
import org.dromara.portal.domain.vo.PortalVoucherBatchVo;
import org.dromara.portal.domain.vo.PortalVoucherReportVo;
import org.dromara.portal.domain.vo.PortalVoucherRuleVo;
import org.dromara.portal.domain.vo.PortalVoucherVo;
import org.dromara.portal.mapper.PortalUserSiteMapper;
import org.dromara.portal.mapper.PortalVoucherBatchMapper;
import org.dromara.portal.mapper.PortalVoucherLogMapper;
import org.dromara.portal.mapper.PortalVoucherMapper;
import org.dromara.portal.mapper.PortalVoucherRuleMapper;
import org.dromara.portal.platform.PlatformClient;
import org.dromara.portal.service.IPortalVoucherService;
import org.dromara.portal.service.impl.PortalWalletLedger.IssueSpec;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 券补 服务层实现（只在公共 AI 平台用；园区版、校园版门户不管券，入驻 / 学生认证通过时经平台内部接口触发自动发券）
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class PortalVoucherServiceImpl implements IPortalVoucherService {

    /**
     * 自动发券有失败的：说明前面加这个标记，门户保留「未推送」，下次补推时重试（同一来源只发一次，不会重复发）
     */
    public static final String RETRY_MARK = "[retry]";

    /**
     * 失败说明写进申请摘要时会去掉上面的标记。申请中心靠这句话认出「还要重试发券」，改文案时两边一起改
     */
    public static final String RETRY_HINT = "发放失败";

    private static final String RULE_ON = "0";
    private static final String RULE_OFF = "1";
    private static final Map<String, String> TRIGGER_EDITION = Map.of(
        "park_settle", "park", "edu_student", "edu", "edu_settle", "edu");
    private static final Set<String> TRIGGERS = Set.of(PortalVoucherRule.TRIGGER_NONE, "park_settle", "edu_student", "edu_settle");
    private static final List<String> EDITION_ORDER = List.of("park", "edu", "ai");
    private static final Map<String, String> EDITION_LABELS = Map.of("park", "园区版", "edu", "校园版", "ai", "AI 平台");
    private static final Map<String, String> TYPE_LABELS = Map.of(PortalVoucher.MODEL, "模型券", PortalVoucher.COMPUTE, "算力券");
    private static final Pattern MOBILE = Pattern.compile("^1[3-9]\\d{9}$");
    private static final String PREVIEW_KEY = "portal:voucher:preview:";
    private static final Duration PREVIEW_TTL = Duration.ofMinutes(15);
    private static final int MAX_BATCH_USERS = 5000;
    private static final int PREVIEW_SAMPLE = 50;
    private static final int EXPORT_MAX = 10000;
    /**
     * 批量发放的节奏：超过 PACE_FROM 人时每人间隔 PACE_MS；遇到 Token 超市限流（HTTP 429）等 LIMIT_WAIT_MS 再试，最多 LIMIT_RETRIES 次
     */
    private static final int PACE_FROM = 20;
    private static final long PACE_MS = 1500;
    private static final long LIMIT_WAIT_MS = 60_000;
    private static final int LIMIT_RETRIES = 25;
    private static final DateTimeFormatter BATCH_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final PortalVoucherRuleMapper ruleMapper;
    private final PortalVoucherMapper voucherMapper;
    private final PortalVoucherBatchMapper batchMapper;
    private final PortalVoucherLogMapper logMapper;
    private final PortalUserSiteMapper siteMapper;
    private final PortalWalletService walletService;
    private final PlatformClient platform;

    /**
     * 批量发放在后台逐个发（一次只跑一个批次，避免同时打满 Token 超市）
     */
    private final ExecutorService batchExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "portal-voucher-batch");
        thread.setDaemon(true);
        return thread;
    });

    @PreDestroy
    public void shutdown() {
        batchExecutor.shutdownNow();
    }

    // ------------------------------------------------------------------ 券种与规则

    @Override
    public PageResult<PortalVoucherRuleVo> queryRules(PageQuery pageQuery) {
        Page<PortalVoucherRuleVo> page = ruleMapper.selectVoPage(pageQuery.build(), new LambdaQueryWrapper<PortalVoucherRule>()
            .orderByAsc(PortalVoucherRule::getSort)
            .orderByAsc(PortalVoucherRule::getCreateTime));
        page.getRecords().forEach(vo -> vo.setIssuedCount(voucherMapper.selectCount(new LambdaQueryWrapper<PortalVoucher>()
            .eq(PortalVoucher::getRuleId, vo.getRuleId()))));
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public List<PortalVoucherRuleVo> listRules() {
        return ruleMapper.selectVoList(new LambdaQueryWrapper<PortalVoucherRule>()
            .orderByAsc(PortalVoucherRule::getSort)
            .orderByAsc(PortalVoucherRule::getCreateTime));
    }

    @Override
    public PortalVoucherRuleVo queryRule(Long ruleId) {
        return ruleMapper.selectVoById(ruleId);
    }

    @Override
    public Boolean insertRule(PortalVoucherRuleBo bo) {
        requirePlatform();
        checkTrigger(bo.getTriggerEvent());
        PortalVoucherRule rule = MapstructUtils.convert(bo, PortalVoucherRule.class);
        rule.setRuleId(null);
        // 新建的券种一律先不自动发放，填好面值后再开启
        rule.setStatus(RULE_OFF);
        rule.setEnableTime(null);
        rule.setSort(bo.getSort() == null ? 0 : bo.getSort());
        return ruleMapper.insert(rule) > 0;
    }

    @Override
    public Boolean updateRule(PortalVoucherRuleBo bo) {
        requirePlatform();
        checkTrigger(bo.getTriggerEvent());
        PortalVoucherRule old = ruleMapper.selectById(bo.getRuleId());
        if (old == null) {
            throw new ServiceException("券种不存在");
        }
        boolean on = RULE_ON.equals(old.getStatus());
        if (on && bo.getAmount().signum() <= 0) {
            throw new ServiceException("自动发放开着的券种面值必须大于 0；要停发请先关闭自动发放");
        }
        if (on && PortalVoucherRule.TRIGGER_NONE.equals(bo.getTriggerEvent())) {
            throw new ServiceException("自动发放开着时不能改成「只用于批量发放」，请先关闭自动发放");
        }
        PortalVoucherRule update = MapstructUtils.convert(bo, PortalVoucherRule.class);
        update.setStatus(null);
        // 开着的规则换了发放时机：按重新开启处理，只给之后审核通过的发
        update.setEnableTime(on && !Objects.equals(old.getTriggerEvent(), bo.getTriggerEvent()) ? LocalDateTime.now() : null);
        return ruleMapper.updateById(update) > 0;
    }

    @Override
    public Boolean changeRuleStatus(Long ruleId, String status) {
        requirePlatform();
        PortalVoucherRule rule = ruleMapper.selectById(ruleId);
        if (rule == null) {
            throw new ServiceException("券种不存在");
        }
        if (RULE_ON.equals(status)) {
            if (PortalVoucherRule.TRIGGER_NONE.equals(rule.getTriggerEvent())) {
                throw new ServiceException("这个券种只用于批量发放，不需要开启自动发放");
            }
            if (rule.getAmount() == null || rule.getAmount().signum() <= 0) {
                throw new ServiceException("请先填写面值（大于 0）再开启自动发放");
            }
        } else if (!RULE_OFF.equals(status)) {
            throw new ServiceException("状态不正确");
        }
        PortalVoucherRule update = new PortalVoucherRule();
        update.setRuleId(ruleId);
        update.setStatus(status);
        if (RULE_ON.equals(status)) {
            update.setEnableTime(LocalDateTime.now());
        }
        log.info("券种 {}（{}）自动发放{}", ruleId, rule.getRuleName(), RULE_ON.equals(status) ? "开启" : "关闭");
        return ruleMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteRules(Collection<Long> ruleIds) {
        requirePlatform();
        boolean used = voucherMapper.exists(new LambdaQueryWrapper<PortalVoucher>().in(PortalVoucher::getRuleId, ruleIds))
            || batchMapper.exists(new LambdaQueryWrapper<PortalVoucherBatch>().in(PortalVoucherBatch::getRuleId, ruleIds));
        if (used) {
            throw new ServiceException("已经发过券的券种不能删除（券补报表要用），可以关闭自动发放");
        }
        return ruleMapper.deleteByIds(ruleIds) > 0;
    }

    private static void checkTrigger(String trigger) {
        if (!TRIGGERS.contains(trigger)) {
            throw new ServiceException("发放时机不正确");
        }
    }

    // ------------------------------------------------------------------ 券记录

    @Override
    public PageResult<PortalVoucherVo> queryVouchers(PortalVoucherBo bo, PageQuery pageQuery) {
        Page<PortalVoucherVo> page = voucherMapper.selectVoPage(pageQuery.build(), voucherQuery(bo));
        fillUsers(page.getRecords());
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public List<PortalVoucherVo> exportVouchers(PortalVoucherBo bo) {
        List<PortalVoucherVo> list = voucherMapper.selectVoList(voucherQuery(bo).last("limit " + EXPORT_MAX));
        fillUsers(list);
        return list;
    }

    private LambdaQueryWrapper<PortalVoucher> voucherQuery(PortalVoucherBo bo) {
        List<Long> phoneUsers = null;
        if (StringUtils.isNotBlank(bo.getPhone())) {
            phoneUsers = siteMapper.selectByPhones(List.of(bo.getPhone().trim())).stream()
                .map(row -> Long.valueOf(String.valueOf(row.get("userId")))).toList();
            if (phoneUsers.isEmpty()) {
                phoneUsers = List.of(-1L);
            }
        }
        return new LambdaQueryWrapper<PortalVoucher>()
            .eq(bo.getUserId() != null, PortalVoucher::getUserId, bo.getUserId())
            .in(phoneUsers != null, PortalVoucher::getUserId, phoneUsers)
            .eq(StringUtils.isNotBlank(bo.getVoucherType()), PortalVoucher::getVoucherType, bo.getVoucherType())
            .eq(StringUtils.isNotBlank(bo.getStatus()), PortalVoucher::getStatus, bo.getStatus())
            .eq(StringUtils.isNotBlank(bo.getEdition()), PortalVoucher::getEdition, bo.getEdition())
            .eq(StringUtils.isNotBlank(bo.getSource()), PortalVoucher::getSource, bo.getSource())
            .eq(StringUtils.isNotBlank(bo.getBatchNo()), PortalVoucher::getBatchNo, bo.getBatchNo())
            .eq(bo.getRuleId() != null, PortalVoucher::getRuleId, bo.getRuleId())
            .orderByDesc(PortalVoucher::getCreateTime);
    }

    private void fillUsers(List<PortalVoucherVo> list) {
        List<Long> ids = list.stream().map(PortalVoucherVo::getUserId).filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, Map<String, Object>> users = new HashMap<>();
        for (Map<String, Object> row : voucherMapper.selectUserBriefs(ids)) {
            users.put(Long.valueOf(String.valueOf(row.get("userId"))), row);
        }
        list.forEach(vo -> {
            Map<String, Object> user = users.get(vo.getUserId());
            if (user != null) {
                vo.setUserName(StringUtils.blankToDefault(Objects.toString(user.get("nickName"), ""), Objects.toString(user.get("userName"), "")));
                vo.setPhone(Objects.toString(user.get("phone"), Objects.toString(user.get("userName"), "")));
            }
        });
    }

    @Override
    public PortalVoucherVo voidVoucher(Long voucherId, String reason) {
        requirePlatform();
        PortalVoucher done = walletService.voidManual(voucherId, "运营作废：" + StringUtils.blankToDefault(StringUtils.trim(reason), "未写原因"));
        if (done == null) {
            throw new ServiceException("这张券不是可用状态，不能作废");
        }
        return voucherMapper.selectVoById(voucherId);
    }

    @Override
    public Map<String, Integer> runHourly() {
        requirePlatform();
        return walletService.runHourly();
    }

    // ------------------------------------------------------------------ 批量发放

    @Override
    public Map<String, Object> previewBatch(PortalVoucherBatchBo bo) {
        requirePlatform();
        PortalVoucherRule rule = ruleMapper.selectById(bo.getRuleId());
        if (rule == null) {
            throw new ServiceException("券种不存在");
        }
        if (rule.getAmount() == null || rule.getAmount().signum() <= 0) {
            throw new ServiceException("这个券种的面值是 0，请先在「券种与规则」里填写面值");
        }
        List<Long> userIds;
        List<String> unmatched = new ArrayList<>();
        List<String> invalid = new ArrayList<>();
        String targetValue;
        String edition;
        if ("edition".equals(bo.getTargetType())) {
            String target = StringUtils.trimToEmpty(bo.getTargetEdition());
            if (!EDITION_LABELS.containsKey(target)) {
                throw new ServiceException("请选择发给哪个版本的用户");
            }
            boolean verified = Boolean.TRUE.equals(bo.getVerifiedOnly()) && !"ai".equals(target);
            userIds = switch (target) {
                case "park" -> verified ? siteMapper.selectApprovedUsers("park", "settle") : siteMapper.selectSiteUsers("park");
                case "edu" -> verified ? siteMapper.selectApprovedUsers("edu", "student") : siteMapper.selectSiteUsers("edu");
                default -> siteMapper.selectPlatformUsers();
            };
            targetValue = target + (verified ? ":verified" : "");
            edition = target;
        } else {
            Set<String> phones = new LinkedHashSet<>();
            for (String item : StringUtils.trimToEmpty(bo.getPhones()).split("[\\s,，;；、]+")) {
                if (StringUtils.isBlank(item)) {
                    continue;
                }
                if (MOBILE.matcher(item).matches()) {
                    phones.add(item);
                } else if (invalid.size() < 100) {
                    invalid.add(item);
                }
            }
            if (phones.isEmpty()) {
                throw new ServiceException("名单里没有有效的手机号");
            }
            Map<String, Long> byPhone = new HashMap<>();
            List<String> all = new ArrayList<>(phones);
            for (int i = 0; i < all.size(); i += 500) {
                for (Map<String, Object> row : siteMapper.selectByPhones(all.subList(i, Math.min(all.size(), i + 500)))) {
                    Long uid = Long.valueOf(String.valueOf(row.get("userId")));
                    byPhone.putIfAbsent(Objects.toString(row.get("phone"), ""), uid);
                    byPhone.putIfAbsent(Objects.toString(row.get("userName"), ""), uid);
                }
            }
            userIds = new ArrayList<>();
            for (String phone : phones) {
                Long uid = byPhone.get(phone);
                if (uid == null) {
                    unmatched.add(phone);
                } else if (!userIds.contains(uid)) {
                    userIds.add(uid);
                }
            }
            targetValue = String.join("\n", phones);
            edition = StringUtils.isBlank(bo.getEdition()) ? "ai" : bo.getEdition();
        }
        if (userIds.isEmpty()) {
            throw new ServiceException(unmatched.isEmpty() ? "没有找到可以发放的用户" : "名单里的手机号都还没有注册 AI 平台账号");
        }
        if (userIds.size() > MAX_BATCH_USERS) {
            throw new ServiceException("一次最多发给 " + MAX_BATCH_USERS + " 人，请缩小范围分批发放");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        Map<String, String> cached = new HashMap<>();
        cached.put("ruleId", String.valueOf(rule.getRuleId()));
        cached.put("targetType", bo.getTargetType());
        cached.put("targetValue", targetValue);
        cached.put("edition", edition);
        cached.put("remark", StringUtils.trimToEmpty(bo.getRemark()));
        cached.put("operator", String.valueOf(LoginHelper.getUserId()));
        cached.put("userIds", userIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
        RedisUtils.setCacheObject(PREVIEW_KEY + token, cached, PREVIEW_TTL);

        List<Map<String, Object>> sample = siteMapper.selectPreview(userIds.subList(0, Math.min(PREVIEW_SAMPLE, userIds.size())));
        sample.forEach(row -> row.put("phone", maskPhone(Objects.toString(row.get("phone"), ""))));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("count", userIds.size());
        data.put("voucherName", rule.getRuleName());
        data.put("voucherType", rule.getVoucherType());
        data.put("amount", rule.getAmount());
        data.put("validDays", rule.getValidDays());
        data.put("totalAmount", rule.getAmount().multiply(BigDecimal.valueOf(userIds.size())));
        data.put("expireDate", LocalDate.now().plusDays(rule.getValidDays()).format(DAY));
        data.put("edition", edition);
        data.put("sample", sample);
        data.put("unmatched", unmatched.subList(0, Math.min(100, unmatched.size())));
        data.put("unmatchedCount", unmatched.size());
        data.put("invalid", invalid);
        return data;
    }

    @Override
    public String confirmBatch(String previewToken) {
        requirePlatform();
        String key = PREVIEW_KEY + StringUtils.trimToEmpty(previewToken);
        Map<String, String> cached = RedisUtils.getCacheObject(key);
        if (cached == null) {
            throw new ServiceException("预览已过期，请重新预览后再确认");
        }
        if (!Objects.equals(cached.get("operator"), String.valueOf(LoginHelper.getUserId()))) {
            throw new ServiceException("这份预览不是当前账号生成的，请重新预览");
        }
        // 一份预览只能确认一次
        RedisUtils.deleteObject(key);
        PortalVoucherRule rule = ruleMapper.selectById(Long.valueOf(cached.get("ruleId")));
        if (rule == null) {
            throw new ServiceException("券种不存在");
        }
        String[] ids = StringUtils.trimToEmpty(cached.get("userIds")).split(",");
        PortalVoucherBatch batch = new PortalVoucherBatch();
        batch.setBatchNo(LocalDateTime.now().format(BATCH_TIME) + ThreadLocalRandom.current().nextInt(1000, 10000));
        batch.setRuleId(rule.getRuleId());
        batch.setVoucherType(rule.getVoucherType());
        batch.setVoucherName(rule.getRuleName());
        batch.setAmount(rule.getAmount());
        batch.setValidDays(rule.getValidDays());
        batch.setTargetType(cached.get("targetType"));
        batch.setTargetValue(cached.get("targetValue"));
        batch.setUserIds(cached.get("userIds"));
        batch.setEdition(cached.get("edition"));
        batch.setUserCount(ids.length);
        batch.setIssuedCount(0);
        batch.setFailedCount(0);
        batch.setStatus(PortalVoucherBatch.RUNNING);
        batch.setRemark(StringUtils.substring(cached.get("remark"), 0, 500));
        batchMapper.insert(batch);
        log.info("批量发券 {}：{} {} 元 × {} 人（{}）", batch.getBatchNo(), rule.getRuleName(), rule.getAmount(), ids.length, batch.getEdition());
        String batchNo = batch.getBatchNo();
        batchExecutor.submit(() -> processBatch(batchNo));
        return batchNo;
    }

    /**
     * 按批次里确认过的名单逐个发；已经发过的跳过，所以重启后可以安全地续发
     */
    private void processBatch(String batchNo) {
        PortalVoucherBatch batch = batchMapper.selectById(batchNo);
        if (batch == null || !PortalVoucherBatch.RUNNING.equals(batch.getStatus())) {
            return;
        }
        PortalVoucherRule rule = ruleMapper.selectById(batch.getRuleId());
        String scope = rule == null ? null : rule.getScopeNote();
        String remark = "批量发放" + (StringUtils.isBlank(batch.getRemark()) ? "" : "：" + batch.getRemark());
        List<Long> ids = Arrays.stream(StringUtils.trimToEmpty(batch.getUserIds()).split(","))
            .filter(StringUtils::isNotBlank).map(Long::valueOf).toList();
        int issued = 0;
        int failed = 0;
        List<String> fails = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            Long userId = ids.get(i);
            String error = null;
            for (int attempt = 0; attempt <= LIMIT_RETRIES; attempt++) {
                try {
                    boolean done = voucherMapper.exists(new LambdaQueryWrapper<PortalVoucher>()
                        .eq(PortalVoucher::getBatchNo, batchNo).eq(PortalVoucher::getUserId, userId));
                    if (!done) {
                        walletService.issue(new IssueSpec(userId, batch.getVoucherType(), batch.getVoucherName(), batch.getAmount(),
                            batch.getValidDays(), scope, "batch", batch.getEdition(), batch.getRuleId(), batchNo, null, remark,
                            batch.getCreateBy()));
                    }
                    error = null;
                    break;
                } catch (Exception e) {
                    error = e.getMessage();
                    if (error == null || !error.contains("HTTP 429") || attempt == LIMIT_RETRIES || !pause(LIMIT_WAIT_MS)) {
                        break;
                    }
                    // Token 超市按来源 IP 限流（接口每 180 秒 360 次；给新用户开户要登录，每 20 分钟 20 次）：等一会儿再发这个人
                    log.info("批量发券 {}：Token 超市限流，{} 秒后重试用户 {}", batchNo, LIMIT_WAIT_MS / 1000, userId);
                }
            }
            if (error == null) {
                issued++;
            } else {
                failed++;
                if (fails.size() < 10) {
                    fails.add("用户 " + userId + "：" + error);
                }
                log.warn("批量发券 {} 给用户 {} 失败：{}", batchNo, userId, error);
            }
            if ((i + 1) % 20 == 0) {
                progress(batchNo, issued, failed, null, null);
            }
            if (ids.size() > PACE_FROM) {
                // 人多时放慢一点，给 Token 超市的限流和其他请求留余量（每人约 3 次 Token 超市调用）
                pause(PACE_MS);
            }
        }
        progress(batchNo, issued, failed, failed == 0 ? PortalVoucherBatch.DONE : PortalVoucherBatch.PARTIAL,
            fails.isEmpty() ? null : StringUtils.substring(String.join("\n", fails), 0, 2000));
        log.info("批量发券 {} 完成：发出 {}，失败 {}", batchNo, issued, failed);
    }

    private static boolean pause(long millis) {
        try {
            Thread.sleep(millis);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private void progress(String batchNo, int issued, int failed, String status, String failNote) {
        batchMapper.update(null, new LambdaUpdateWrapper<PortalVoucherBatch>()
            .eq(PortalVoucherBatch::getBatchNo, batchNo)
            .set(PortalVoucherBatch::getIssuedCount, issued)
            .set(PortalVoucherBatch::getFailedCount, failed)
            .set(status != null, PortalVoucherBatch::getStatus, status)
            .set(failNote != null, PortalVoucherBatch::getFailNote, failNote)
            .set(PortalVoucherBatch::getUpdateTime, LocalDateTime.now()));
    }

    @Override
    public PageResult<PortalVoucherBatchVo> queryBatches(PageQuery pageQuery) {
        Page<PortalVoucherBatchVo> page = batchMapper.selectVoPage(pageQuery.build(), new LambdaQueryWrapper<PortalVoucherBatch>()
            .orderByDesc(PortalVoucherBatch::getCreateTime));
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public void resumeBatches() {
        if (platform.isRemote()) {
            return;
        }
        for (PortalVoucherBatch batch : batchMapper.selectList(new LambdaQueryWrapper<PortalVoucherBatch>()
            .select(PortalVoucherBatch::getBatchNo)
            .eq(PortalVoucherBatch::getStatus, PortalVoucherBatch.RUNNING))) {
            log.info("续发没发完的批次 {}", batch.getBatchNo());
            String batchNo = batch.getBatchNo();
            batchExecutor.submit(() -> processBatch(batchNo));
        }
    }

    // ------------------------------------------------------------------ 券补报表

    @Override
    public List<PortalVoucherReportVo> report(LocalDate start, LocalDate end, String edition) {
        if (end.isBefore(start)) {
            throw new ServiceException("结束日期不能早于开始日期");
        }
        LocalDateTime from = start.atStartOfDay();
        LocalDateTime to = end.plusDays(1).atStartOfDay();
        String ed = StringUtils.isBlank(edition) ? null : edition;
        Map<String, PortalVoucherReportVo> rows = new LinkedHashMap<>();
        for (Map<String, Object> m : logMapper.selectSummary(from, to, ed)) {
            PortalVoucherReportVo row = row(rows, str(m.get("edition")), str(m.get("voucherType")));
            fillFlow(row, m);
        }
        for (Map<String, Object> m : voucherMapper.selectRemainSummary(ed)) {
            PortalVoucherReportVo row = row(rows, str(m.get("edition")), str(m.get("voucherType")));
            row.setRemainAmount(big(m.get("remainAmount")));
            row.setRemainUsers(num(m.get("remainUsers")));
        }
        List<PortalVoucherReportVo> list = new ArrayList<>(rows.values());
        list.sort(Comparator.comparingInt((PortalVoucherReportVo r) -> editionRank(r.getEdition()))
            .thenComparing(PortalVoucherReportVo::getVoucherType));
        PortalVoucherReportVo total = new PortalVoucherReportVo();
        total.setEdition("all");
        total.setEditionLabel("合计");
        total.setVoucherTypeLabel(ed == null ? "全部版本" : EDITION_LABELS.getOrDefault(ed, ed));
        Map<String, Object> overall = logMapper.selectOverall(from, to, ed);
        if (overall != null) {
            fillFlow(total, overall);
        }
        Map<String, Object> remain = voucherMapper.selectRemainOverall(ed);
        if (remain != null) {
            total.setRemainAmount(big(remain.get("remainAmount")));
            total.setRemainUsers(num(remain.get("remainUsers")));
        }
        list.add(total);
        return list;
    }

    private static PortalVoucherReportVo row(Map<String, PortalVoucherReportVo> rows, String edition, String type) {
        return rows.computeIfAbsent(edition + ":" + type, k -> {
            PortalVoucherReportVo row = new PortalVoucherReportVo();
            row.setEdition(edition);
            row.setEditionLabel(EDITION_LABELS.getOrDefault(edition, edition));
            row.setVoucherType(type);
            row.setVoucherTypeLabel(TYPE_LABELS.getOrDefault(type, type));
            return row;
        });
    }

    private static void fillFlow(PortalVoucherReportVo row, Map<String, Object> m) {
        row.setIssueAmount(big(m.get("issueAmount")));
        row.setIssueCount(num(m.get("issueCount")));
        row.setIssueUsers(num(m.get("issueUsers")));
        row.setUseAmount(big(m.get("useAmount")));
        row.setUseUsers(num(m.get("useUsers")));
        row.setVoidAmount(big(m.get("voidAmount")));
        row.setVoidUsers(num(m.get("voidUsers")));
    }

    private static int editionRank(String edition) {
        int i = EDITION_ORDER.indexOf(edition);
        return i < 0 ? EDITION_ORDER.size() : i;
    }

    // ------------------------------------------------------------------ 自动发放与算力券

    @Override
    public String issueForEvent(String trigger, String refKey, Long platformUserId, LocalDateTime auditTime) {
        if (platform.isRemote() || !TRIGGER_EDITION.containsKey(trigger)) {
            return null;
        }
        List<PortalVoucherRule> rules = ruleMapper.selectList(new LambdaQueryWrapper<PortalVoucherRule>()
                .eq(PortalVoucherRule::getTriggerEvent, trigger)
                .eq(PortalVoucherRule::getStatus, RULE_ON)
                .gt(PortalVoucherRule::getAmount, BigDecimal.ZERO)
                .orderByAsc(PortalVoucherRule::getSort))
            .stream()
            // 只给开启之后审核通过的发：开启前已经通过的，要补发请用批量发放
            .filter(r -> r.getEnableTime() != null && (auditTime == null || !auditTime.isBefore(r.getEnableTime())))
            .toList();
        if (rules.isEmpty()) {
            return null;
        }
        if (platformUserId == null) {
            return "没有关联 AI 平台账号，未自动发券";
        }
        List<String> notes = new ArrayList<>();
        boolean failed = false;
        for (PortalVoucherRule rule : rules) {
            try {
                PortalVoucher voucher = walletService.issue(new IssueSpec(platformUserId, rule.getVoucherType(), rule.getRuleName(),
                    rule.getAmount(), rule.getValidDays(), rule.getScopeNote(), "auto", TRIGGER_EDITION.get(trigger),
                    rule.getRuleId(), null, refKey, "审核通过自动发放", null));
                notes.add(voucher == null ? rule.getRuleName() + "（之前已发过）"
                    : rule.getRuleName() + " " + rule.getAmount().stripTrailingZeros().toPlainString() + " 元，"
                    + voucher.getExpireTime().format(DAY) + " 到期");
            } catch (Exception e) {
                failed = true;
                notes.add(rule.getRuleName() + " " + RETRY_HINT + "，稍后自动重试");
                log.error("自动发券失败：规则 {}，来源 {}，用户 {}：{}", rule.getRuleId(), refKey, platformUserId, e.getMessage());
            }
        }
        String note = "已自动发放：" + String.join("；", notes);
        return failed ? RETRY_MARK + note : note;
    }

    @Override
    public List<PortalVoucherVo> computeVouchersOf(Long platformUserId) {
        return platformUserId == null ? List.of() : walletService.availableCompute(platformUserId);
    }

    // ------------------------------------------------------------------ 工具

    private void requirePlatform() {
        if (platform.isRemote()) {
            throw new ServiceException("券补由公共 AI 平台（ai-ops）统一管理");
        }
    }

    private static String maskPhone(String phone) {
        return phone.length() == 11 ? phone.substring(0, 3) + "****" + phone.substring(7) : phone;
    }

    private static String str(Object value) {
        return value == null ? "" : value.toString();
    }

    private static BigDecimal big(Object value) {
        if (value instanceof BigDecimal b) {
            return b;
        }
        return value == null ? BigDecimal.ZERO : new BigDecimal(value.toString());
    }

    private static Long num(Object value) {
        return value instanceof Number n ? n.longValue() : value == null ? 0L : Long.parseLong(value.toString());
    }

}
