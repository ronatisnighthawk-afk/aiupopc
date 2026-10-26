package org.dromara.portal.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 券记录查询条件（后台列表、导出）
 */
@Data
public class PortalVoucherBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 持券人（平台用户ID）
     */
    private Long userId;

    /**
     * 持券人手机号或账号
     */
    private String phone;

    /**
     * 券种（1模型券 2算力券）
     */
    private String voucherType;

    /**
     * 状态（0可用 1已用完 2已过期 3已作废）
     */
    private String status;

    /**
     * 记入版本（park / edu / ai）
     */
    private String edition;

    /**
     * 发放方式（auto / batch）
     */
    private String source;

    private String batchNo;

    private Long ruleId;

}
