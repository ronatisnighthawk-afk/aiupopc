package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.portal.domain.PortalModel;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 门户模型视图对象 portal_model
 */
@Data
@AutoMapper(target = PortalModel.class)
public class PortalModelVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long modelId;

    private String modelName;

    private String displayName;

    private String vendor;

    private String modelType;

    private String tags;

    private String contextLength;

    private String description;

    private BigDecimal inputPrice;

    private BigDecimal outputPrice;

    private String priceUnit;

    private String priceNote;

    private String icon;

    private String isRecommend;

    private Integer sort;

    private String source;

    private String status;

    private String remark;

    private LocalDateTime createTime;

}
