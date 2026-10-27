package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.portal.domain.PortalVoucher;
import org.dromara.portal.domain.vo.PortalVoucherVo;
import org.dromara.portal.mapper.PortalVoucherMapper;
import org.dromara.portal.service.impl.PortalWalletLedger.IssueSpec;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 钱包（公共 AI 平台）：一个人一份 Token 余额，模型券、算力券都记在平台。
 * <p>
 * 规则（2026-10-26 定）：先扣券、后扣余额；券到期没用完的作废，计入券补报表。单笔记账见 {@link PortalWalletLedger}；
 * 记账与到期作废每小时跑一次（{@link org.dromara.portal.runner.PortalVoucherJob}），用户打开钱包时也会先记一次账。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class PortalWalletService {

    /**
     * 「快到期」提醒的天数
     */
    private static final int EXPIRING_DAYS = 7;
    private static final int PACE_FROM = 100;
    private static final long PACE_MS = 600;

    private final PortalWalletLedger ledger;
    private final PortalVoucherMapper voucherMapper;
    private final PortalNewapiAccountService accountService;
    private final PortalNotifyService notifyService;
    private final PortalNotifySmsService smsService;

    /**
     * 发一张券；同一条规则对同一来源、同一批次对同一个人已经发过的，返回 null
     */
    public PortalVoucher issue(IssueSpec spec) {
        if (PortalVoucher.MODEL.equals(spec.voucherType())) {
            ledger.prepare(spec.userId());
        }
        PortalVoucher voucher;
        try {
            voucher = ledger.issue(spec);
        } catch (DuplicateKeyException e) {
            return null;
        }
        notifyService.voucherIssued(voucher);
        return voucher;
    }

    /**
     * 用户的钱包：先记一次账，再给出余额、券余额和券列表（可用的排在前面）
     */
    public Map<String, Object> wallet(Long userId) {
        Map<String, Object> user = null;
        String error = null;
        try {
            ledger.prepare(userId);
            user = ledger.settle(userId);
        } catch (Exception e) {
            log.warn("用户 {} 打开钱包时记账失败：{}", userId, e.getMessage());
            error = "余额暂时查不到，请稍后刷新";
        }
        List<PortalVoucherVo> vouchers = voucherMapper.selectVoList(new LambdaQueryWrapper<PortalVoucher>()
            .eq(PortalVoucher::getUserId, userId)
            .orderByAsc(PortalVoucher::getStatus)
            .orderByAsc(PortalVoucher::getExpireTime)
            .last("limit 100"));
        LocalDateTime now = LocalDateTime.now();
        BigDecimal modelRemain = BigDecimal.ZERO;
        BigDecimal computeRemain = BigDecimal.ZERO;
        PortalVoucherVo expiring = null;
        for (PortalVoucherVo vo : vouchers) {
            hideInternal(vo);
            if (!PortalVoucher.AVAILABLE.equals(vo.getStatus())) {
                continue;
            }
            BigDecimal remain = vo.getRemainAmount() == null ? BigDecimal.ZERO : vo.getRemainAmount();
            if (PortalVoucher.MODEL.equals(vo.getVoucherType())) {
                modelRemain = modelRemain.add(remain);
            } else {
                computeRemain = computeRemain.add(remain);
            }
            if (expiring == null && vo.getExpireTime() != null && vo.getExpireTime().isBefore(now.plusDays(EXPIRING_DAYS))) {
                expiring = vo;
            }
        }
        Map<String, Object> data = new LinkedHashMap<>();
        if (user != null) {
            data.put("balance", plain(accountService.toYuan(user.get("quota"))));
            data.put("used", plain(accountService.toYuan(user.get("used_quota"))));
            data.put("requestCount", user.get("request_count"));
        }
        data.put("error", error);
        data.put("modelVoucherRemain", plain(modelRemain));
        data.put("computeVoucherRemain", plain(computeRemain));
        data.put("expiring", expiring);
        data.put("vouchers", vouchers);
        return data;
    }

    /**
     * 每小时一次：给持有可用模型券的人记账，然后作废已到期的券；接着提醒 7 天内到期的券（每张只提醒一次），
     * 再重试没发出去的通知短信。返回处理数量（ai-ops「立即记账与到期处理」也走这里）
     */
    public Map<String, Integer> runHourly() {
        int settled = 0;
        int expired = 0;
        int failed = 0;
        List<Long> users = voucherMapper.selectUsersWithModelVouchers();
        for (Long userId : users) {
            try {
                ledger.settle(userId);
                settled++;
            } catch (Exception e) {
                failed++;
                log.warn("用户 {} 记账失败，下一轮再试：{}", userId, e.getMessage());
            }
            paceIfMany(users.size());
        }
        List<PortalVoucher> due = voucherMapper.selectList(new LambdaQueryWrapper<PortalVoucher>()
            .select(PortalVoucher::getVoucherId)
            .eq(PortalVoucher::getStatus, PortalVoucher.AVAILABLE)
            .le(PortalVoucher::getExpireTime, LocalDateTime.now())
            .orderByAsc(PortalVoucher::getExpireTime));
        for (PortalVoucher voucher : due) {
            try {
                PortalVoucher done = ledger.voidOne(voucher.getVoucherId(), PortalVoucher.EXPIRED, "到期作废");
                if (done != null && PortalVoucher.EXPIRED.equals(done.getStatus())) {
                    expired++;
                    notifyService.voucherVoided(done);
                }
            } catch (Exception e) {
                failed++;
                log.warn("券 {} 到期作废失败，下一轮再试：{}", voucher.getVoucherId(), e.getMessage());
            }
            paceIfMany(due.size());
        }
        int reminded = 0;
        int smsRetried = 0;
        try {
            reminded = notifyService.remindExpiring();
            smsRetried = smsService.retryPending();
        } catch (Exception e) {
            log.warn("券快到期提醒或通知短信重试失败，下一轮再试：{}", e.getMessage());
        }
        Map<String, Integer> result = new LinkedHashMap<>();
        result.put("settled", settled);
        result.put("expired", expired);
        result.put("failed", failed);
        result.put("reminded", reminded);
        result.put("smsRetried", smsRetried);
        return result;
    }

    /**
     * 人多时每个人之间停一下：Token 超市按来源 IP 限流（接口每 180 秒 360 次），记账一人一次、作废一张两次
     */
    private static void paceIfMany(int total) {
        if (total > PACE_FROM) {
            try {
                Thread.sleep(PACE_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * 运营手动作废一张可用的券（模型券回收 min(券剩余, 余额)）
     */
    public PortalVoucher voidManual(Long voucherId, String reason) {
        PortalVoucher done = ledger.voidOne(voucherId, PortalVoucher.VOIDED, reason);
        if (done != null && PortalVoucher.VOIDED.equals(done.getStatus())) {
            notifyService.voucherVoided(done);
        }
        return done;
    }

    /**
     * 算力券抵扣
     */
    public BigDecimal deductCompute(Long userId, BigDecimal amount, String ref) {
        return ledger.deductCompute(userId, amount.setScale(2, RoundingMode.HALF_UP), ref);
    }

    /**
     * 这个人现在可用的算力券（审批算力申请时选择抵扣）
     */
    public List<PortalVoucherVo> availableCompute(Long userId) {
        List<PortalVoucherVo> list = voucherMapper.selectVoList(new LambdaQueryWrapper<PortalVoucher>()
            .eq(PortalVoucher::getUserId, userId)
            .eq(PortalVoucher::getVoucherType, PortalVoucher.COMPUTE)
            .eq(PortalVoucher::getStatus, PortalVoucher.AVAILABLE)
            .gt(PortalVoucher::getExpireTime, LocalDateTime.now())
            .gt(PortalVoucher::getRemainAmount, BigDecimal.ZERO)
            .orderByAsc(PortalVoucher::getExpireTime));
        list.forEach(PortalWalletService::hideInternal);
        return list;
    }

    /**
     * 给用户看的券不带内部信息（来源键、批次、备注、发放人）
     */
    static void hideInternal(PortalVoucherVo vo) {
        vo.setRefKey(null);
        vo.setBatchNo(null);
        vo.setRemark(null);
        vo.setCreateBy(null);
        vo.setCreateByName(null);
        vo.setRuleId(null);
        vo.setQuota(null);
        vo.setRemainQuota(null);
        vo.setVoidQuota(null);
    }

    /**
     * 金额统一两位小数（不用科学计数法）
     */
    static BigDecimal plain(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

}
