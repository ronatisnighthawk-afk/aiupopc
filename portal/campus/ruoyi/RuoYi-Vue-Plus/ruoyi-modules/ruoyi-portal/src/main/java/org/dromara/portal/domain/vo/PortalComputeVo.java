package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.portal.domain.PortalCompute;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 门户算力资源视图对象 portal_compute
 */
@Data
@AutoMapper(target = PortalCompute.class)
public class PortalComputeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long computeId;

    private String name;

    private String gpuModel;

    private Integer gpuCount;

    private String gpuMemory;

    private String cpu;

    private String memory;

    private String storage;

    private String deployType;

    private String isDomestic;

    private BigDecimal price;

    private String priceUnit;

    private String minTerm;

    private String stockStatus;

    private String tags;

    private String description;

    private String isRecommend;

    private Integer sort;

    private String status;

    private String remark;

    private LocalDateTime createTime;

}
