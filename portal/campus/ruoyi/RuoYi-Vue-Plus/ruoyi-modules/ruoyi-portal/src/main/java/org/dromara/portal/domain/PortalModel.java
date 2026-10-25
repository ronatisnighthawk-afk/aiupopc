package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.math.BigDecimal;

/**
 * 门户模型表 portal_model
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_model")
public class PortalModel extends BaseEntity {

    /**
     * 模型ID
     */
    @TableId(value = "model_id")
    private Long modelId;

    /**
     * 模型标识（调用接口时使用）
     */
    private String modelName;

    /**
     * 展示名称
     */
    private String displayName;

    /**
     * 厂商
     */
    private String vendor;

    /**
     * 模型类型（1文本 2多模态 3图像 4视频 5语音 6向量）
     */
    private String modelType;

    /**
     * 标签，逗号分隔
     */
    private String tags;

    /**
     * 上下文长度
     */
    private String contextLength;

    /**
     * 简介
     */
    private String description;

    /**
     * 输入价格
     */
    private BigDecimal inputPrice;

    /**
     * 输出价格
     */
    private BigDecimal outputPrice;

    /**
     * 计价单位
     */
    private String priceUnit;

    /**
     * 价格说明
     */
    private String priceNote;

    /**
     * 图标地址
     */
    private String icon;

    /**
     * 是否推荐（Y是 N否）
     */
    private String isRecommend;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * 来源（1手工录入 2new-api同步）
     */
    private String source;

    /**
     * 状态（0上架 1下架）
     */
    private String status;

    /**
     * 备注
     */
    private String remark;

}
