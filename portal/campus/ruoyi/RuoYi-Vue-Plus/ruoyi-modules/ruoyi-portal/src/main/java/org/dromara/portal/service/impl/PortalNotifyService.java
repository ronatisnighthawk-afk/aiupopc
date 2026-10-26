package org.dromara.portal.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.dromara.portal.domain.PortalVoucher;
import org.springframework.stereotype.Service;

/**
 * 通知触达的接口位置（路线图第二步 2B：短信、站内通知、微信服务号）。
 * <p>
 * 2A 只写日志：短信模板、微信服务号开通后，在这里接上发送，调用方（发券、券到期作废、申请状态变化）不用再改。
 */
@Slf4j
@Service
public class PortalNotifyService {

    /**
     * 发券到账
     */
    public void voucherIssued(PortalVoucher voucher) {
        log.info("[通知 2B 待接入] 用户 {} 收到「{}」{} 元，{} 到期", voucher.getUserId(), voucher.getVoucherName(),
            voucher.getAmount(), voucher.getExpireTime());
    }

    /**
     * 券到期或被作废
     */
    public void voucherVoided(PortalVoucher voucher) {
        log.info("[通知 2B 待接入] 用户 {} 的「{}」已{}，作废 {} 元", voucher.getUserId(), voucher.getVoucherName(),
            PortalVoucher.EXPIRED.equals(voucher.getStatus()) ? "到期" : "作废", voucher.getVoidAmount());
    }

    /**
     * 门户的入驻申请、学生认证状态变了（审核结果）
     */
    public void applyStatusChanged(Long platformUserId, String source, String kind, String title, String status) {
        log.info("[通知 2B 待接入] 用户 {} 的{} {}「{}」状态变为 {}", platformUserId, source, kind, title, status);
    }

}
