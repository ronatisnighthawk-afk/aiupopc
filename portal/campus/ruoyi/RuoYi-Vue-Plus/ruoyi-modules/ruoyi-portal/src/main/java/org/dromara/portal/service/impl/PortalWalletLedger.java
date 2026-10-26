package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.portal.domain.PortalVoucher;
import org.dromara.portal.domain.PortalVoucherLog;
import org.dromara.portal.domain.PortalWalletAccount;
import org.dromara.portal.mapper.PortalVoucherLogMapper;
import org.dromara.portal.mapper.PortalVoucherMapper;
import org.dromara.portal.mapper.PortalWalletAccountMapper;
import org.dromara.portal.newapi.NewApiAdminClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 钱包单笔记账（公共 AI 平台）：发一张券、把新增用量摊到券上、作废一张券、算力券抵扣。
 * <p>
 * 每笔一个事务，先锁住这个人的钱包水位行（portal_wallet_account，select … for update），同一个人同一时间只有一笔记账。
 * 每笔最多一个对 Token 超市的改动（充值或回收），放在事务最后一步：它失败整笔回滚，不会出现记了账没到账；
 * 它成功而提交失败的极端情况会打错误日志，按日志人工对账。
 * <p>
 * 模型券记账：Token 超市只有一份额度（quota）和累计用量（used_quota）。水位 used_quota_seen 之后新增的用量，
 * 按到期时间从早到晚摊到可用的模型券上（先到期先扣），摊完的部分才算花的余额；券剩余 = 面值额度 − 摊到的用量。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class PortalWalletLedger {

    private final PortalWalletAccountMapper accountMapper;
    private final PortalVoucherMapper voucherMapper;
    private final PortalVoucherLogMapper logMapper;
    private final PortalNewapiAccountService accountService;
    private final NewApiAdminClient newApi;

    /**
     * 发券参数
     *
     * @param userId      持券人（平台用户ID）
     * @param voucherType 券种（1模型券 2算力券）
     * @param voucherName 券名称
     * @param amount      面值（元）
     * @param validDays   有效期（天）
     * @param scopeNote   用途说明
     * @param source      发放方式（auto / batch）
     * @param edition     记入版本（park / edu / ai）
     * @param ruleId      规则
     * @param batchNo     批次号（批量发放）
     * @param refKey      来源（自动发放，如 park:settle:申请ID）
     * @param remark      备注
     * @param operator    发放人（批量发放时的运营；自动发放为空）
     */
    public record IssueSpec(Long userId, String voucherType, String voucherName, BigDecimal amount, int validDays,
                            String scopeNote, String source, String edition, Long ruleId, String batchNo, String refKey,
                            String remark, Long operator) {
    }

    /**
     * 第一次给这个人记账前建水位（事务外调用：可能要当场开通 Token 账号）；之前的用量不摊到任何券上
     */
    public void prepare(Long userId) {
        PortalNewapiAccountService.Account account = accountService.ensure(userId);
        PortalWalletAccount row = accountMapper.selectById(userId);
        if (row != null && Objects.equals(row.getNewapiUserId(), account.newapiUserId())) {
            return;
        }
        long used = toLong(newApi.getUser(account.newapiUserId()).get("used_quota"));
        if (row == null) {
            accountMapper.insertIgnore(userId, account.newapiUserId(), used);
        } else {
            // Token 账号重新开通过（极少见）：水位跟着新账号重置
            log.warn("用户 {} 的 Token 账号由 {} 换成 {}，钱包水位重置", userId, row.getNewapiUserId(), account.newapiUserId());
            row.setNewapiUserId(account.newapiUserId());
            row.setUsedQuotaSeen(used);
            row.setUpdateTime(LocalDateTime.now());
            accountMapper.updateById(row);
        }
    }

    /**
     * 发一张券。同一条规则对同一来源（refKey）、同一批次对同一个人只能发一次：重复时抛 DuplicateKeyException，整笔回滚
     */
    @Transactional(rollbackFor = Exception.class)
    public PortalVoucher issue(IssueSpec spec) {
        boolean model = PortalVoucher.MODEL.equals(spec.voucherType());
        LocalDateTime now = LocalDateTime.now();
        PortalWalletAccount account = null;
        long quota = 0;
        if (model) {
            account = lock(spec.userId());
            // 先把之前的用量记到已有的券上，新券从现在开始抵扣
            settleLocked(account, now);
            quota = accountService.fromYuan(spec.amount());
            if (quota <= 0) {
                throw new ServiceException("面值太小，换算成额度为 0");
            }
        }
        PortalVoucher voucher = new PortalVoucher();
        voucher.setUserId(spec.userId());
        voucher.setVoucherType(spec.voucherType());
        voucher.setVoucherName(spec.voucherName());
        voucher.setAmount(spec.amount());
        voucher.setQuota(model ? quota : null);
        voucher.setRemainQuota(model ? quota : null);
        voucher.setRemainAmount(model ? accountService.toYuan(quota) : spec.amount());
        voucher.setScopeNote(spec.scopeNote());
        voucher.setStatus(PortalVoucher.AVAILABLE);
        voucher.setExpireTime(now.plusDays(spec.validDays()));
        voucher.setSource(spec.source());
        voucher.setEdition(spec.edition());
        voucher.setRuleId(spec.ruleId());
        voucher.setBatchNo(spec.batchNo());
        voucher.setRefKey(spec.refKey());
        voucher.setRemark(StringUtils.substring(spec.remark(), 0, 500));
        voucher.setCreateTime(now);
        voucher.setCreateBy(spec.operator());
        voucherMapper.insert(voucher);
        writeLog(voucher, PortalVoucherLog.ISSUE, model ? quota : null, voucher.getRemainAmount(),
            spec.batchNo() != null ? spec.batchNo() : spec.refKey(), now, null);
        if (model) {
            // 最后一步：充值失败整笔回滚，券不会凭空出现
            newApi.addQuota(account.getNewapiUserId(), quota);
        }
        log.info("发券：用户 {}，{} {} 元（{}，{}），到期 {}", spec.userId(), spec.voucherName(), spec.amount(),
            spec.source(), spec.edition(), voucher.getExpireTime());
        return voucher;
    }

    /**
     * 把这个人的新增用量摊到模型券上，返回 Token 超市的用户信息（余额 quota、累计用量 used_quota）
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> settle(Long userId) {
        PortalWalletAccount account = lock(userId);
        return settleLocked(account, LocalDateTime.now());
    }

    /**
     * 作废一张可用的券（到期或运营手动）。模型券先记一次用量，再回收 min(券剩余, 当前余额)；算力券直接清零。
     * 不是可用状态的返回 null
     *
     * @param status 作废后的状态（2已过期 3已作废）
     */
    @Transactional(rollbackFor = Exception.class)
    public PortalVoucher voidOne(Long voucherId, String status, String reason) {
        PortalVoucher voucher = voucherMapper.selectById(voucherId);
        if (voucher == null || !PortalVoucher.AVAILABLE.equals(voucher.getStatus())) {
            return null;
        }
        LocalDateTime now = LocalDateTime.now();
        if (!PortalVoucher.MODEL.equals(voucher.getVoucherType())) {
            BigDecimal remain = nz(voucher.getRemainAmount());
            PortalVoucher update = voided(voucherId, status, now, reason, voucher.getRemark());
            update.setRemainAmount(BigDecimal.ZERO);
            update.setVoidAmount(remain);
            voucherMapper.updateById(update);
            writeLog(voucher, PortalVoucherLog.VOID, null, remain, null, now, reason);
            return voucherMapper.selectById(voucherId);
        }
        PortalWalletAccount account = lock(voucher.getUserId());
        Map<String, Object> user = settleLocked(account, now);
        voucher = voucherMapper.selectById(voucherId);
        if (!PortalVoucher.AVAILABLE.equals(voucher.getStatus())) {
            // 刚好被用完
            return voucher;
        }
        long remain = voucher.getRemainQuota() == null ? 0 : voucher.getRemainQuota();
        long balance = Math.max(0, toLong(user.get("quota")));
        long recover = Math.min(remain, balance);
        String note = reason;
        if (recover < remain) {
            note = reason + "；余额不足，只回收了 " + accountService.toYuan(recover).toPlainString() + " 元";
        }
        PortalVoucher update = voided(voucherId, status, now, note, voucher.getRemark());
        update.setRemainQuota(0L);
        update.setRemainAmount(BigDecimal.ZERO);
        update.setVoidQuota(recover);
        update.setVoidAmount(accountService.toYuan(recover));
        voucherMapper.updateById(update);
        writeLog(voucher, PortalVoucherLog.VOID, recover, accountService.toYuan(recover), null, now, note);
        if (recover > 0) {
            // 最后一步：回收失败整笔回滚，下一轮再试
            newApi.addQuota(account.getNewapiUserId(), -recover);
        }
        log.info("作废模型券 {}（用户 {}）：剩余额度 {}，回收 {}，{}", voucherId, voucher.getUserId(), remain, recover, note);
        return voucherMapper.selectById(voucherId);
    }

    /**
     * 算力券抵扣：按到期时间从早到晚扣这个人可用的算力券，返回抵扣金额。可用的不够时整笔不扣
     */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal deductCompute(Long userId, BigDecimal amount, String ref) {
        LocalDateTime now = LocalDateTime.now();
        List<PortalVoucher> vouchers = voucherMapper.selectList(new LambdaQueryWrapper<PortalVoucher>()
            .eq(PortalVoucher::getUserId, userId)
            .eq(PortalVoucher::getVoucherType, PortalVoucher.COMPUTE)
            .eq(PortalVoucher::getStatus, PortalVoucher.AVAILABLE)
            .gt(PortalVoucher::getExpireTime, now)
            .gt(PortalVoucher::getRemainAmount, BigDecimal.ZERO)
            .orderByAsc(PortalVoucher::getExpireTime)
            .orderByAsc(PortalVoucher::getVoucherId)
            .last("for update"));
        BigDecimal available = vouchers.stream().map(v -> nz(v.getRemainAmount())).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (amount.compareTo(available) > 0) {
            throw new ServiceException("算力券余额不足：最多可以抵扣 " + available.stripTrailingZeros().toPlainString() + " 元");
        }
        BigDecimal left = amount;
        for (PortalVoucher voucher : vouchers) {
            if (left.signum() <= 0) {
                break;
            }
            BigDecimal take = left.min(nz(voucher.getRemainAmount()));
            BigDecimal remain = nz(voucher.getRemainAmount()).subtract(take);
            PortalVoucher update = new PortalVoucher();
            update.setVoucherId(voucher.getVoucherId());
            update.setRemainAmount(remain);
            if (remain.signum() == 0) {
                update.setStatus(PortalVoucher.USED_UP);
            }
            voucherMapper.updateById(update);
            writeLog(voucher, PortalVoucherLog.DEDUCT, null, take, ref, now, "算力申请抵扣");
            left = left.subtract(take);
        }
        log.info("算力券抵扣：用户 {}，{} 元（{}）", userId, amount, ref);
        return amount;
    }

    /**
     * 锁住水位行。必须先 {@link #prepare(Long)}
     */
    private PortalWalletAccount lock(Long userId) {
        PortalWalletAccount account = accountMapper.lockById(userId);
        if (account == null) {
            throw new ServiceException("钱包还没有开通，请稍后再试");
        }
        return account;
    }

    /**
     * 在锁内记账：读 Token 超市的累计用量，新增部分先到期先扣地摊到可用的模型券上
     */
    private Map<String, Object> settleLocked(PortalWalletAccount account, LocalDateTime now) {
        Map<String, Object> user = newApi.getUser(account.getNewapiUserId());
        long used = toLong(user.get("used_quota"));
        long seen = account.getUsedQuotaSeen() == null ? 0 : account.getUsedQuotaSeen();
        long delta = used - seen;
        if (delta > 0) {
            List<PortalVoucher> vouchers = voucherMapper.selectList(new LambdaQueryWrapper<PortalVoucher>()
                .eq(PortalVoucher::getUserId, account.getUserId())
                .eq(PortalVoucher::getVoucherType, PortalVoucher.MODEL)
                .eq(PortalVoucher::getStatus, PortalVoucher.AVAILABLE)
                .gt(PortalVoucher::getRemainQuota, 0)
                .orderByAsc(PortalVoucher::getExpireTime)
                .orderByAsc(PortalVoucher::getVoucherId));
            for (PortalVoucher voucher : vouchers) {
                if (delta <= 0) {
                    break;
                }
                long take = Math.min(voucher.getRemainQuota(), delta);
                long remain = voucher.getRemainQuota() - take;
                PortalVoucher update = new PortalVoucher();
                update.setVoucherId(voucher.getVoucherId());
                update.setRemainQuota(remain);
                update.setRemainAmount(accountService.toYuan(remain));
                if (remain == 0) {
                    update.setStatus(PortalVoucher.USED_UP);
                }
                voucherMapper.updateById(update);
                writeLog(voucher, PortalVoucherLog.USE, take, accountService.toYuan(take), null, now, null);
                delta -= take;
            }
        } else if (delta < 0) {
            // 累计用量变少（Token 超市退款冲正）：只挪水位，不往券上加回
            log.warn("用户 {} 的累计用量由 {} 变为 {}，只调整水位", account.getUserId(), seen, used);
        }
        if (used != seen) {
            PortalWalletAccount update = new PortalWalletAccount();
            update.setUserId(account.getUserId());
            update.setUsedQuotaSeen(used);
            update.setUpdateTime(now);
            accountMapper.updateById(update);
            account.setUsedQuotaSeen(used);
        }
        return user;
    }

    private static PortalVoucher voided(Long voucherId, String status, LocalDateTime now, String note, String oldRemark) {
        PortalVoucher update = new PortalVoucher();
        update.setVoucherId(voucherId);
        update.setStatus(status);
        update.setVoidTime(now);
        String remark = StringUtils.isBlank(oldRemark) ? note : oldRemark + "；" + note;
        update.setRemark(StringUtils.substring(remark, 0, 500));
        return update;
    }

    private void writeLog(PortalVoucher voucher, String event, Long quota, BigDecimal amount, String ref, LocalDateTime now, String remark) {
        PortalVoucherLog row = new PortalVoucherLog();
        row.setVoucherId(voucher.getVoucherId());
        row.setUserId(voucher.getUserId());
        row.setVoucherType(voucher.getVoucherType());
        row.setEdition(voucher.getEdition());
        row.setEventType(event);
        row.setQuota(quota);
        row.setAmount(nz(amount));
        row.setRef(StringUtils.substring(ref, 0, 64));
        row.setCreateTime(now);
        row.setRemark(StringUtils.substring(remark, 0, 500));
        logMapper.insert(row);
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    static long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return value == null ? 0 : Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

}
