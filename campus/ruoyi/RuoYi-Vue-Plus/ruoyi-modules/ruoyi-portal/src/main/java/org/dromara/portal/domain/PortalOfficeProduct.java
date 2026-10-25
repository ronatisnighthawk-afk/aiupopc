package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * AI 办公产品表 portal_office_product
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_office_product")
public class PortalOfficeProduct extends BaseEntity {

    /**
     * 产品ID
     */
    @TableId(value = "product_id")
    private Long productId;

    /**
     * 产品名称
     */
    private String name;

    /**
     * 厂商
     */
    private String vendor;

    /**
     * 分类（1综合办公 2编程开发 3电商运营 4内容创作 5行业应用）
     */
    private String category;

    /**
     * 一句话介绍
     */
    private String slogan;

    /**
     * 产品介绍
     */
    private String description;

    /**
     * 核心能力，一行一条
     */
    private String highlights;

    /**
     * 典型场景，一行一条
     */
    private String scenarios;

    /**
     * 适合谁用
     */
    private String audience;

    /**
     * 价格说明
     */
    private String priceNote;

    /**
     * 是否可申请试用（Y是 N否）
     */
    private String trialEnabled;

    /**
     * 官网地址
     */
    private String officialUrl;

    /**
     * 渠道推广链接：门户「了解产品」经平台记录点击后跳转到这里，没填用官网地址
     */
    private String promoUrl;

    /**
     * 标签，逗号分隔
     */
    private String tags;

    /**
     * 是否推荐（Y是 N否）
     */
    private String isRecommend;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * 状态（0上架 1下架）
     */
    private String status;

    /**
     * 备注
     */
    private String remark;

}
