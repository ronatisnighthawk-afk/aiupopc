package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDateTime;

/**
 * 门户资讯表 portal_news
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_news")
public class PortalNews extends BaseEntity {

    /**
     * 资讯ID
     */
    @TableId(value = "news_id")
    private Long newsId;

    /**
     * 标题
     */
    private String title;

    /**
     * 分类（1平台动态 2政策资讯 3行业资讯）
     */
    private String category;

    /**
     * 封面图地址
     */
    private String cover;

    /**
     * 摘要
     */
    private String summary;

    /**
     * 正文
     */
    private String content;

    /**
     * 来源
     */
    private String source;

    /**
     * 是否置顶（Y是 N否）
     */
    private String isTop;

    /**
     * 发布时间
     */
    private LocalDateTime publishTime;

    /**
     * 浏览量
     */
    private Integer viewCount;

    /**
     * 状态（0上架 1下架）
     */
    private String status;

    /**
     * 备注
     */
    private String remark;

}
