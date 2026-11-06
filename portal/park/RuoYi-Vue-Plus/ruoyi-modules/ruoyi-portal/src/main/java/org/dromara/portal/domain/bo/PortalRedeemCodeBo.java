package org.dromara.portal.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 兑换码查询条件（后台列表）。客户备注在 remark 列，随生成写入，列表在 Vo 里展示，这里不按备注筛选。
 */
@Data
public class PortalRedeemCodeBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 兑换码（模糊匹配，可不带短横线）
     */
    private String code;

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 批次名称（模糊匹配）
     */
    private String batchName;

    /**
     * 状态（0未使用 1已使用 2已作废）
     */
    private String status;

}
