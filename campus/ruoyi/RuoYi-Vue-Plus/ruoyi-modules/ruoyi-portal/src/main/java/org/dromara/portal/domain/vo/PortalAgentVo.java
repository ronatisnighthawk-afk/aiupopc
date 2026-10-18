package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.portal.domain.PortalAgent;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 门户智能体视图对象 portal_agent
 */
@Data
@AutoMapper(target = PortalAgent.class)
public class PortalAgentVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long agentId;

    private String name;

    private String category;

    private String icon;

    private String description;

    private String tags;

    private String appUrl;

    private String openMode;

    private String needLogin;

    private String isRecommend;

    private Integer sort;

    private Integer viewCount;

    private String status;

    private String remark;

    private LocalDateTime createTime;

}
