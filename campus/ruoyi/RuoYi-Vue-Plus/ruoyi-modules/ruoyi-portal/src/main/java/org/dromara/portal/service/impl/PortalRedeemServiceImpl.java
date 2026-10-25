package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.PortalRedeemCode;
import org.dromara.portal.domain.bo.PortalRedeemCodeBo;
import org.dromara.portal.domain.vo.PortalRedeemCodeVo;
import org.dromara.portal.mapper.PortalRedeemCodeMapper;
import org.dromara.portal.newapi.NewApiAdminClient;
import org.dromara.portal.service.IPortalRedeemService;
import org.dromara.portal.service.impl.PortalNewapiAccountService.Account;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 兑换码 服务层实现
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class PortalRedeemServiceImpl implements IPortalRedeemService {

    private static final String UNUSED = "0";
    private static final String USED = "1";
    private static final String VOIDED = "2";
    /**
     * 去掉 0/O、1/I 等容易看错的字符；16 位 32 进制约 80 位随机，猜中的概率可以忽略
     */
    private static final char[] ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
    private static final int CODE_LENGTH = 16;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter BATCH_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final PortalRedeemCodeMapper baseMapper;
    private final PortalNewapiAccountService accountService;
    private final NewApiAdminClient newApi;

    @Override
    public PageResult<PortalRedeemCodeVo> queryPageList(PortalRedeemCodeBo bo, PageQuery pageQuery) {
        String code = StringUtils.isBlank(bo.getCode()) ? null : format(bo.getCode(), false);
        LambdaQueryWrapper<PortalRedeemCode> lqw = new LambdaQueryWrapper<PortalRedeemCode>()
            .like(code != null, PortalRedeemCode::getCode, code)
            .eq(StringUtils.isNotBlank(bo.getBatchNo()), PortalRedeemCode::getBatchNo, bo.getBatchNo())
            .like(StringUtils.isNotBlank(bo.getBatchName()), PortalRedeemCode::getBatchName, bo.getBatchName())
            .eq(StringUtils.isNotBlank(bo.getStatus()), PortalRedeemCode::getStatus, bo.getStatus())
            .orderByDesc(PortalRedeemCode::getCreateTime)
            .orderByAsc(PortalRedeemCode::getCode);
        Page<PortalRedeemCodeVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public List<String> generate(int count, BigDecimal amount, String batchName, LocalDateTime expireTime, String remark) {
        if (count < 1 || count > 500) {
            throw new ServiceException("一次生成 1-500 个");
        }
        BigDecimal value = amount.setScale(2, RoundingMode.HALF_UP);
        if (value.compareTo(new BigDecimal("0.01")) < 0 || value.compareTo(new BigDecimal("100000")) > 0) {
            throw new ServiceException("面值在 0.01-100000 元之间");
        }
        if (expireTime != null && expireTime.isBefore(LocalDateTime.now())) {
            throw new ServiceException("兑换截止时间不能早于现在");
        }
        String batchNo = LocalDateTime.now().format(BATCH_TIME) + randomChars(4);
        List<String> codes = new ArrayList<>(count);
        while (codes.size() < count) {
            PortalRedeemCode row = new PortalRedeemCode();
            row.setCode(format(randomChars(CODE_LENGTH), true));
            row.setBatchNo(batchNo);
            row.setBatchName(batchName.trim());
            row.setAmount(value);
            row.setStatus(UNUSED);
            row.setExpireTime(expireTime);
            row.setRemark(remark);
            try {
                baseMapper.insert(row);
                codes.add(row.getCode());
            } catch (DuplicateKeyException e) {
                // 极小概率撞号，换一个重来
                log.warn("兑换码撞号，重新生成");
            }
        }
        log.info("生成兑换码 {} 个，批次 {}（{}），面值 {} 元", count, batchNo, batchName, value);
        return codes;
    }

    @Override
    public int voidCodes(Collection<Long> ids) {
        return baseMapper.update(null, new LambdaUpdateWrapper<PortalRedeemCode>()
            .in(PortalRedeemCode::getCodeId, ids)
            .eq(PortalRedeemCode::getStatus, UNUSED)
            .set(PortalRedeemCode::getStatus, VOIDED));
    }

    @Override
    public int deleteCodes(Collection<Long> ids) {
        return baseMapper.delete(new LambdaQueryWrapper<PortalRedeemCode>()
            .in(PortalRedeemCode::getCodeId, ids)
            .ne(PortalRedeemCode::getStatus, USED));
    }

    @Override
    public Map<String, Object> redeem(Long userId, String input) {
        String code = format(input, true);
        if (code == null) {
            throw new ServiceException("兑换码格式不正确，应为 16 位字母和数字");
        }
        PortalRedeemCode row = baseMapper.selectOne(new LambdaQueryWrapper<PortalRedeemCode>().eq(PortalRedeemCode::getCode, code));
        if (row == null) {
            throw new ServiceException("兑换码不存在，请核对后重新输入");
        }
        if (USED.equals(row.getStatus())) {
            throw new ServiceException("这个兑换码已经被使用过了");
        }
        if (VOIDED.equals(row.getStatus())) {
            throw new ServiceException("这个兑换码已作废");
        }
        if (row.getExpireTime() != null && row.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new ServiceException("这个兑换码已过兑换截止时间");
        }
        if (!newApi.isConfigured()) {
            throw new ServiceException("充值暂不可用，请联系平台运营");
        }
        // 先占用兑换码（条件更新保证同一个码只能被兑换一次），再充值；充值失败就把码退回
        LocalDateTime now = LocalDateTime.now();
        int claimed = baseMapper.update(null, new LambdaUpdateWrapper<PortalRedeemCode>()
            .eq(PortalRedeemCode::getCodeId, row.getCodeId())
            .eq(PortalRedeemCode::getStatus, UNUSED)
            .set(PortalRedeemCode::getStatus, USED)
            .set(PortalRedeemCode::getUsedBy, userId)
            .set(PortalRedeemCode::getUsedTime, now));
        if (claimed == 0) {
            throw new ServiceException("这个兑换码已经被使用过了");
        }
        long quota = accountService.fromYuan(row.getAmount());
        Account account;
        try {
            account = accountService.ensure(userId);
            newApi.addQuota(account.newapiUserId(), quota);
        } catch (Exception e) {
            baseMapper.update(null, new LambdaUpdateWrapper<PortalRedeemCode>()
                .eq(PortalRedeemCode::getCodeId, row.getCodeId())
                .eq(PortalRedeemCode::getUsedBy, userId)
                .set(PortalRedeemCode::getStatus, UNUSED)
                .set(PortalRedeemCode::getUsedBy, null)
                .set(PortalRedeemCode::getUsedTime, null));
            log.error("兑换码 {} 充值失败，已退回：{}", row.getCodeId(), e.getMessage());
            throw new ServiceException("充值失败，兑换码未被使用，请稍后再试");
        }
        baseMapper.update(null, new LambdaUpdateWrapper<PortalRedeemCode>()
            .eq(PortalRedeemCode::getCodeId, row.getCodeId())
            .set(PortalRedeemCode::getUsedQuota, quota));
        log.info("用户 {} 兑换 {} 元（兑换码 {}，额度 {}）", userId, row.getAmount(), row.getCodeId(), quota);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("amount", row.getAmount());
        try {
            result.putAll(accountService.balance(account));
        } catch (Exception e) {
            // 余额查询失败不影响已经完成的充值
            log.warn("兑换后查询余额失败：{}", e.getMessage());
        }
        return result;
    }

    @Override
    public PageResult<PortalRedeemCodeVo> queryMyPage(Long userId, PageQuery pageQuery) {
        Page<PortalRedeemCodeVo> page = baseMapper.selectVoPage(pageQuery.build(), new LambdaQueryWrapper<PortalRedeemCode>()
            .eq(PortalRedeemCode::getUsedBy, userId)
            .eq(PortalRedeemCode::getStatus, USED)
            .orderByDesc(PortalRedeemCode::getUsedTime));
        // 批次与备注是运营内部信息
        page.getRecords().forEach(vo -> {
            vo.setBatchNo(null);
            vo.setBatchName(null);
            vo.setRemark(null);
            vo.setCreateBy(null);
        });
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    private static String randomChars(int length) {
        char[] out = new char[length];
        for (int i = 0; i < length; i++) {
            out[i] = ALPHABET[RANDOM.nextInt(ALPHABET.length)];
        }
        return new String(out);
    }

    /**
     * 统一成 XXXX-XXXX-XXXX-XXXX：忽略大小写、空格和短横线。full=true 时要求正好 16 位，否则返回 null；
     * full=false 用于后台模糊查询，只做大写和分组
     */
    private static String format(String input, boolean full) {
        String raw = input == null ? "" : input.toUpperCase().replaceAll("[^0-9A-Z]", "");
        if (full && raw.length() != CODE_LENGTH) {
            return null;
        }
        if (!full) {
            return raw.length() >= CODE_LENGTH ? format(raw, true) : raw;
        }
        return String.join("-", raw.substring(0, 4), raw.substring(4, 8), raw.substring(8, 12), raw.substring(12, 16));
    }

}
