package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.math.BigDecimal;

/**
 * 门户算力资源表 portal_compute
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_compute")
public class PortalCompute extends BaseEntity {

    /**
     * 算力资源ID
     */
    @TableId(value = "compute_id")
    private Long computeId;

    /**
     * 产品名称
     */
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
     * 参考价格，为空时显示咨询报价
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
