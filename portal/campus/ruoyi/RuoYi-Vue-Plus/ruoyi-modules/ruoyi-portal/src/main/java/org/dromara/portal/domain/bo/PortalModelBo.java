package org.dromara.portal.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.portal.domain.PortalModel;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 门户模型业务对象 portal_model
 */
@Data
@AutoMapper(target = PortalModel.class, reverseConvertGenerate = false)
public class PortalModelBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 模型ID
     */
    @NotNull(message = "模型ID不能为空", groups = {EditGroup.class})
    private Long modelId;

    /**
     * 模型标识（调用接口时使用）
     */
    @NotBlank(message = "模型标识不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 100, message = "模型标识不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String modelName;

    /**
     * 展示名称
     */
    @Size(max = 100, message = "展示名称不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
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
    @Size(max = 1000, message = "简介不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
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
