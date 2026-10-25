package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.portal.domain.PortalJob;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 门户岗位视图对象 portal_job
 */
@Data
@AutoMapper(target = PortalJob.class)
public class PortalJobVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long jobId;

    private String title;

    private String company;

    private String city;

    private String jobType;

    private String category;

    private String track;

    private LocalDate deadline;

    private String salary;

    private String education;

    private String experience;

    private Integer headcount;

    private String tags;

    private String description;

    private String isRecommend;

    private Integer sort;

    private LocalDateTime publishTime;

    private Integer viewCount;

    private String status;

    /**
     * 门户发布人，公开接口不返回
     */
    private Long publisherId;

    /**
     * 发布人账号
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "publisherId")
    private String publisherName;

    /**
     * 发布方联系方式，公开接口不返回
     */
    private String contactInfo;

    private String auditStatus;

    private String auditRemark;

    private String remark;

    private LocalDateTime createTime;

}
