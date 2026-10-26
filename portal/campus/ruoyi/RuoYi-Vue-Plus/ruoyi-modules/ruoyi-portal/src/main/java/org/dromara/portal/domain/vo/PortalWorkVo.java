package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.portal.domain.PortalWork;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 作品视图对象
 */
@Data
@AutoMapper(target = PortalWork.class)
public class PortalWorkVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long workId;

    private String title;

    private String workType;

    private String track;

    private String linkUrl;

    private String description;

    private String tags;

    private String auditStatus;

    private String auditRemark;

    private Long auditBy;

    /**
     * 审核人账号（后台用）
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "auditBy")
    private String auditByName;

    private LocalDateTime auditTime;

    private Integer viewCount;

    private Integer sort;

    /**
     * 来源（空为成员自己提交，aigc 为 AIGC 创作平台审核通过后同步，门户显示「AI 生成」标识）
     */
    private String source;

    /**
     * 封面图地址（AIGC 作品）
     */
    private String coverUrl;

    /**
     * 视频地址（AIGC 作品）
     */
    private String mediaUrl;

    /**
     * 作者ID
     */
    private Long createBy;

    /**
     * 作者昵称（取自成员主页，不是登录账号）
     */
    private String authorName;

    /**
     * 作者是否已通过学生认证
     */
    private Boolean authorVerified;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

}
