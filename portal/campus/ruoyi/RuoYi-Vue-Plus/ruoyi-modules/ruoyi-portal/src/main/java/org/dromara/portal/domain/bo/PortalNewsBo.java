package org.dromara.portal.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.portal.domain.PortalNews;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 门户资讯业务对象 portal_news
 */
@Data
@AutoMapper(target = PortalNews.class, reverseConvertGenerate = false)
public class PortalNewsBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 资讯ID
     */
    @NotNull(message = "资讯ID不能为空", groups = {EditGroup.class})
    private Long newsId;

    /**
     * 标题
     */
    @NotBlank(message = "标题不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 200, message = "标题不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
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
    @Size(max = 500, message = "摘要不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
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
     * 状态（0上架 1下架）
     */
    private String status;

    /**
     * 备注
     */
    private String remark;

}
