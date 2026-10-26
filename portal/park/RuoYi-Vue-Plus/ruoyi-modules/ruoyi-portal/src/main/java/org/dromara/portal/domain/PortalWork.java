package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDateTime;

/**
 * 成员作品表 portal_work，作者就是 create_by
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_work")
public class PortalWork extends BaseEntity {

    /**
     * 作品ID
     */
    @TableId(value = "work_id")
    private Long workId;

    /**
     * 作品名称
     */
    private String title;

    /**
     * 作品类型（1短视频 2设计作品 3小程序/应用 4智能体 5文章/报告 9其他）
     */
    private String workType;

    /**
     * 赛道（1校园生活 2数字城市 3文旅非遗 4商业变现）
     */
    private String track;

    /**
     * 作品链接
     */
    private String linkUrl;

    /**
     * 作品说明（已转义的 HTML）
     */
    private String description;

    /**
     * 标签，逗号分隔
     */
    private String tags;

    /**
     * 审核状态（0待审核 1已通过 2已驳回 3已下架）
     */
    private String auditStatus;

    /**
     * 审核意见
     */
    private String auditRemark;

    /**
     * 审核人
     */
    private Long auditBy;

    /**
     * 审核时间
     */
    private LocalDateTime auditTime;

    /**
     * 浏览量
     */
    private Integer viewCount;

    /**
     * 排序，越小越靠前
     */
    private Integer sort;

    /**
     * 来源（空为成员自己提交，aigc 为 AIGC 创作平台审核通过后同步）
     */
    private String source;

    /**
     * 来源里的作品编号（AIGC 作品ID）
     */
    private String sourceRef;

    /**
     * 封面图地址（AIGC 作品的视频封面）
     */
    private String coverUrl;

    /**
     * 视频地址（AIGC 作品，详情页直接播放）
     */
    private String mediaUrl;

    /**
     * 备注
     */
    private String remark;

}
