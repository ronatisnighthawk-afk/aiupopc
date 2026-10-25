package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.portal.domain.PortalOfficeProduct;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 办公产品视图对象 portal_office_product
 */
@Data
@AutoMapper(target = PortalOfficeProduct.class)
public class PortalOfficeProductVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long productId;

    private String name;

    private String vendor;

    private String category;

    private String slogan;

    private String description;

    private String highlights;

    private String scenarios;

    private String audience;

    private String priceNote;

    private String trialEnabled;

    /**
     * 官网地址（门户接口不返回，跳转统一经平台记录点击）
     */
    private String officialUrl;

    /**
     * 渠道推广链接（门户接口不返回）
     */
    private String promoUrl;

    private String tags;

    private String isRecommend;

    private Integer sort;

    private String status;

    private String remark;

    private LocalDateTime createTime;

    /**
     * 是否配置了跳转链接（门户据此显示「了解产品」按钮）
     */
    private Boolean linkable;

    /**
     * 「了解产品」点击次数（后台列表）
     */
    private Long clickCount;

    /**
     * 咨询线索数（后台列表）
     */
    private Long leadCount;

}
