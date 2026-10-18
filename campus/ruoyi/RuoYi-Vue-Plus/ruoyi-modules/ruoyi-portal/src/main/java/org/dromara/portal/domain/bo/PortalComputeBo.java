package org.dromara.portal.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.portal.domain.PortalCompute;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 门户算力资源业务对象 portal_compute
 */
@Data
@AutoMapper(target = PortalCompute.class, reverseConvertGenerate = false)
public class PortalComputeBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 算力资源ID
     */
    @NotNull(message = "算力资源ID不能为空", groups = {EditGroup.class})
    private Long computeId;

    /**
     * 产品名称
     */
    @NotBlank(message = "产品名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 100, message = "产品名称不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String name;

    /**
     * GPU/NPU 型号
     */
    private String gpuModel;

    /**
     * 卡数
     */
    private Integer gpuCount;

    /**
     * 单卡显存
     */
    private String gpuMemory;

    /**
     * CPU
     */
    private String cpu;

    /**
     * 内存
     */
    private String memory;

    /**
     * 存储
     */
    private String storage;

    /**
     * 部署方式（1裸金属 2虚拟机 3容器）
     */
    private String deployType;

    /**
     * 是否国产（Y是 N否）
     */
    private String isDomestic;

    /**
     * 参考价格
     */
    private BigDecimal price;

    /**
     * 计价单位
     */
    private String priceUnit;

    /**
     * 最短租期
     */
    private String minTerm;

    /**
     * 库存状态（0充足 1紧张 2售罄）
     */
    private String stockStatus;

    /**
     * 标签，逗号分隔
     */
    private String tags;

    /**
     * 简介
     */
    @Size(max = 1000, message = "简介不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String description;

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
