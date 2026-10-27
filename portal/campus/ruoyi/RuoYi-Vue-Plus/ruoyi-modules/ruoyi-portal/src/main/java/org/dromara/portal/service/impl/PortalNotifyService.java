package org.dromara.portal.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.portal.domain.PortalApplySummary;
import org.dromara.portal.domain.PortalComputeApply;
import org.dromara.portal.domain.PortalCooperationApply;
import org.dromara.portal.domain.PortalMessage;
import org.dromara.portal.domain.PortalOfficeLead;
import org.dromara.portal.domain.PortalVoucher;
import org.dromara.portal.mapper.PortalMessageMapper;
import org.dromara.portal.platform.PlatformClient;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 通知触达（路线图第二步 2B 前半：站内消息 + 短信；微信服务号等认证后再接）。只在公共 AI 平台发，收件人是平台用户。
 * <p>
 * 每个事件写一条站内消息（AI 平台「我的 → 消息」，园区版、校园版门户的铃铛跳过去看），同一事件只写一次（user_id + ref_key 唯一，
 * 门户重推、重复审核都不会多发）。审核结果类（入驻 / 加入申请、学生认证、算力申请）另发一条短信，见 {@link PortalNotifySmsService}；
 * 券到账、快到期、作废，AI 办公咨询进度和采购合作处理结果只发站内消息。
 * 消息和业务在同一个事务里写，业务回滚就不通知；写消息出错只记日志，不影响业务。
 * 园区版、校园版后端（门户版本）不写消息：门户自己后台处理的社区事务（如门户的合作申请）暂不通知。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class PortalNotifyService {

    public static final String APPLY_RESULT = "apply_result";
    public static final String APPLY_PROGRESS = "apply_progress";
    public static final String VOUCHER_ISSUED = "voucher_issued";
    public static final String VOUCHER_EXPIRING = "voucher_expiring";
    public static final String VOUCHER_VOIDED = "voucher_voided";

    /**
     * 「快到期」提前提醒的天数（与钱包页的快到期提示一致）
     */
    public static final int EXPIRING_DAYS = 7;

    private static final String APPROVED = "1";
    private static final String REJECTED = "2";
    private static final String WALLET_LINK = "/user?tab=wallet";
    private static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Map<String, String> SOURCES = Map.of("park", "园区版", "edu", "校园版");
    private static final Map<String, String> OFFICE_STAGES = Map.of("1", "跟进中", "2", "已开通试用", "3", "已成交", "4", "已关闭");
    private static final Map<String, String> OFFICE_NOTES = Map.of(
        "1", "顾问正在跟进，会按你留下的联系方式联系你。",
        "2", "已为你开通试用，开通信息以顾问联系你时说的为准。",
        "3", "已成交，感谢支持。",
        "4", "这条咨询已关闭；如还有需要，可以重新提交。");

    private final PortalMessageMapper messageMapper;
    private final PortalNotifySmsService smsService;
    private final PlatformClient platform;

    /**
     * 发券到账（审核通过自动发、运营批量发都走这里；只发站内消息）
     */
    public void voucherIssued(PortalVoucher voucher) {
        boolean model = PortalVoucher.MODEL.equals(voucher.getVoucherType());
        String content = (model ? "模型券已充进你的 Token 余额，调用模型时先扣券、后扣余额" : "算力券在运营审批你的算力申请时抵扣")
            + "，" + time(voucher.getExpireTime()) + " 到期，到期没用完的部分作废。"
            + (StringUtils.isNotBlank(voucher.getScopeNote()) ? "用途：" + voucher.getScopeNote() : "");
        send(voucher.getUserId(), PortalMessage.WALLET, VOUCHER_ISSUED,
            "收到「" + voucher.getVoucherName() + "」" + yuan(voucher.getAmount()) + " 元", content, WALLET_LINK,
            "voucher:" + voucher.getVoucherId() + ":issued", null, null);
    }

    /**
     * 券到期或被运营作废
     */
    public void voucherVoided(PortalVoucher voucher) {
        boolean expired = PortalVoucher.EXPIRED.equals(voucher.getStatus());
        BigDecimal amount = voucher.getVoidAmount() == null ? BigDecimal.ZERO : voucher.getVoidAmount();
        String left = amount.signum() > 0 ? "没用完的 " + yuan(amount) + " 元已作废。" : "券里已经没有剩余。";
        String content = expired ? "这张券已到期，" + left : "这张券已被平台运营作废，" + left + "如有疑问请联系平台运营。";
        send(voucher.getUserId(), PortalMessage.WALLET, VOUCHER_VOIDED,
            "「" + voucher.getVoucherName() + "」" + (expired ? "已到期" : "已作废"), content, WALLET_LINK,
            "voucher:" + voucher.getVoucherId() + ":voided", null, null);
    }

    /**
     * 每小时一次（钱包定时任务）：7 天内到期、还有剩余的券各提醒一次。返回提醒张数
     */
    public int remindExpiring() {
        LocalDateTime now = LocalDateTime.now();
        List<PortalVoucher> due = messageMapper.selectExpiringVouchers(now, now.plusDays(EXPIRING_DAYS), EXPIRING_DAYS);
        int n = 0;
        for (PortalVoucher voucher : due) {
            long days = Math.max(1, (Duration.between(now, voucher.getExpireTime()).toHours() + 23) / 24);
            if (send(voucher.getUserId(), PortalMessage.WALLET, VOUCHER_EXPIRING,
                "「" + voucher.getVoucherName() + "」" + days + " 天内到期",
                "还剩 " + yuan(voucher.getRemainAmount()) + " 元，" + time(voucher.getExpireTime()) + " 到期，到期没用完的部分会作废。",
                WALLET_LINK, "voucher:" + voucher.getVoucherId() + ":expiring", null, null)) {
                n++;
            }
        }
        return n;
    }

    /**
     * 门户推来的入驻申请（园区版）/ 加入申请（校园版）、学生认证的审核结果：站内消息 + 短信。
     * 同一次审核只通知一次（去重键带审核时间：门户重推不会重发，驳回后改了再审能再通知）
     */
    public void applyResult(PortalApplySummary summary) {
        String status = summary.getStatus();
        if (summary.getPlatformUserId() == null || !(APPROVED.equals(status) || REJECTED.equals(status))) {
            return;
        }
        String name = applyName(summary.getSource(), summary.getApplyKind());
        String where = SOURCES.getOrDefault(summary.getSource(), "");
        String what = StringUtils.isBlank(summary.getTitle()) ? name : name + "「" + summary.getTitle() + "」";
        String content = "你在" + where + "提交的" + what + (APPROVED.equals(status) ? "已通过审核。" : "没有通过审核，修改后可以重新提交。")
            + remark(summary.getAuditRemark());
        String stamp = summary.getAuditTime() == null ? "0" : summary.getAuditTime().format(STAMP);
        result(summary.getPlatformUserId(), summary.getApplyKind(), name, status, content,
            "/user?tab=apply&kind=" + summary.getApplyKind(),
            "apply:" + summary.getSource() + ":" + summary.getApplyKind() + ":" + summary.getExtApplyId() + ":" + status + ":" + stamp);
    }

    /**
     * 算力申请审核结果（ai-ops 审核）：站内消息 + 短信
     *
     * @param owner 申请人的平台用户（门户转来的没关联平台账号时为空，不通知）
     */
    public void computeAudited(PortalComputeApply apply, Long owner, String status, String auditRemark, BigDecimal voucherAmount) {
        if (owner == null || !(APPROVED.equals(status) || REJECTED.equals(status))) {
            return;
        }
        String what = "算力申请「" + apply.getComputeName() + " × " + (apply.getQuantity() == null ? 1 : apply.getQuantity()) + " 台 / "
            + (apply.getDurationMonths() == null ? 1 : apply.getDurationMonths()) + " 个月」";
        String content = what + (APPROVED.equals(status) ? "已通过审核，运营会联系你安排交付。" : "没有通过审核，修改后可以重新提交。")
            + (voucherAmount != null && voucherAmount.signum() > 0 ? "已用算力券抵扣 " + yuan(voucherAmount) + " 元。" : "")
            + remark(auditRemark);
        result(owner, "compute", "算力申请", status, content, "/user?tab=apply&kind=compute", "compute:" + apply.getApplyId() + ":" + status);
    }

    /**
     * AI 办公咨询的跟进进度（ai-ops 改状态时；只发站内消息，跟进记录是运营内部信息，不写进消息）
     */
    public void officeProgress(PortalOfficeLead lead, Long owner, String status) {
        String stage = OFFICE_STAGES.get(status);
        if (owner == null || stage == null) {
            return;
        }
        String what = "「" + lead.getProductName() + " · " + ("1".equals(lead.getLeadType()) ? "申请试用" : "采购咨询") + "」";
        send(owner, PortalMessage.APPLY, APPLY_PROGRESS, "AI 办公咨询" + stage, "你的 AI 办公咨询" + what + OFFICE_NOTES.get(status),
            "/user?tab=apply&kind=office", "office:" + lead.getLeadId() + ":" + status, null, null);
    }

    /**
     * 采购与合作申请的处理结果（ai-ops 处理；只发站内消息）
     */
    public void coopHandled(PortalCooperationApply apply, String status, String auditRemark) {
        if (apply.getCreateBy() == null || !(APPROVED.equals(status) || REJECTED.equals(status))) {
            return;
        }
        String brief = StringUtils.isBlank(apply.getContent()) ? "" : "「" + StringUtils.abbreviate(apply.getContent().trim(), 30) + "」";
        String content = "你提交的采购与合作申请" + brief + (APPROVED.equals(status) ? "已对接，平台运营会和你联系。" : "已关闭。")
            + (StringUtils.isNotBlank(auditRemark) ? "回复：" + auditRemark.trim() : "");
        send(apply.getCreateBy(), PortalMessage.APPLY, APPLY_PROGRESS, "采购与合作申请" + (APPROVED.equals(status) ? "已对接" : "已关闭"),
            content, "/user?tab=apply&kind=coop", "coop:" + apply.getApplyId() + ":" + status, null, null);
    }

    /**
     * 审核结果：站内消息，这一类开了短信的再发一条短信（模板只有「通过」「未通过」两条，变量是申请类型名称）
     */
    private void result(Long userId, String kind, String name, String status, String content, String link, String refKey) {
        boolean approved = APPROVED.equals(status);
        String templateKey = smsService.enabledFor(kind) ? (approved ? PortalNotifySmsService.APPROVED : PortalNotifySmsService.REJECTED) : null;
        send(userId, PortalMessage.APPLY, APPLY_RESULT, name + (approved ? "已通过" : "未通过"), content, link, refKey,
            templateKey, Map.of("apply", name));
    }

    /**
     * 写一条站内消息（去重键已有就跳过），需要时再记一条短信。返回是否新写了消息
     */
    private boolean send(Long userId, String category, String event, String title, String content, String link, String refKey,
                         String smsTemplateKey, Map<String, String> smsParams) {
        if (userId == null || platform.isRemote()) {
            return false;
        }
        PortalMessage message = new PortalMessage();
        message.setUserId(userId);
        message.setCategory(category);
        message.setEvent(event);
        message.setTitle(StringUtils.substring(title, 0, 100));
        message.setContent(StringUtils.substring(content, 0, 500));
        message.setLink(link);
        message.setRefKey(StringUtils.substring(refKey, 0, 120));
        message.setReadFlag(PortalMessage.UNREAD);
        message.setCreateTime(LocalDateTime.now());
        try {
            messageMapper.insert(message);
        } catch (DuplicateKeyException e) {
            // 同一事件已经通知过
            return false;
        } catch (Exception e) {
            log.warn("站内消息没写进去（用户 {}，{}）：{}", userId, refKey, e.getMessage());
            return false;
        }
        if (smsTemplateKey != null) {
            try {
                smsService.enqueue(message, smsTemplateKey, smsParams);
            } catch (Exception e) {
                log.warn("通知短信没记上（用户 {}，{}）：{}", userId, refKey, e.getMessage());
            }
        }
        return true;
    }

    /**
     * 申请类型在消息和短信里的叫法（短信模板的变量只会是这几个固定名称）
     */
    static String applyName(String source, String kind) {
        if (PortalApplySummary.STUDENT.equals(kind)) {
            return "学生认证";
        }
        if (PortalApplySummary.SETTLE.equals(kind)) {
            return "edu".equals(source) ? "加入申请" : "入驻申请";
        }
        return "算力申请";
    }

    private static String remark(String auditRemark) {
        return StringUtils.isBlank(auditRemark) ? "" : "审核意见：" + auditRemark.trim();
    }

    private static String time(LocalDateTime time) {
        return time == null ? "" : time.format(MINUTE);
    }

    private static String yuan(BigDecimal amount) {
        return amount == null ? "0" : amount.setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

}
