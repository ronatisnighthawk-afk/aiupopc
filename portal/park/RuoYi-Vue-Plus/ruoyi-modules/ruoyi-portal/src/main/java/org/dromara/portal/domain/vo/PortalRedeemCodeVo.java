package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.portal.domain.PortalRedeemCode;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 兑换码视图对象 portal_redeem_code
 */
@Data
@AutoMapper(target = PortalRedeemCode.class)
public class PortalRedeemCodeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long codeId;

    private String code;

    private String batchNo;

    private String batchName;

    private BigDecimal amount;

    private String status;

    private LocalDateTime expireTime;

    private Long usedBy;

    /**
     * 兑换账号
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "usedBy")
    private String usedByName;

    /**
     * 兑换用户来自的版本（park / edu），空为本平台的用户
     */
    private String usedSource;

    /**
     * 其他版本用户的账号名称快照
     */
    private String usedName;

    private LocalDateTime usedTime;

    private Long usedQuota;

    /**
     * 客户备注（交付企业客户时可见，如合同号、客户名）
     */
    private String remark;

    private Long createBy;

    /**
     * 生成人
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "createBy")
    private String createByName;

    private LocalDateTime createTime;

}
