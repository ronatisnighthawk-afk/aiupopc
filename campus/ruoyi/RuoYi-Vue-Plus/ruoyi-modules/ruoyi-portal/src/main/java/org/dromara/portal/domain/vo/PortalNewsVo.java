package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.portal.domain.PortalNews;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 门户资讯视图对象 portal_news
 */
@Data
@AutoMapper(target = PortalNews.class)
public class PortalNewsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long newsId;

    private String title;

    private String category;

    private String cover;

    private String summary;

    private String content;

    private String source;

    private String isTop;

    private LocalDateTime publishTime;

    private Integer viewCount;

    private String status;

    private String remark;

    private LocalDateTime createTime;

}
