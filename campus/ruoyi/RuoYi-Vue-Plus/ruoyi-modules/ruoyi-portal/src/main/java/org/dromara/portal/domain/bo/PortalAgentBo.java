package org.dromara.portal.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.portal.domain.PortalAgent;

import java.io.Serial;
import java.io.Serializable;

/**
 * 门户智能体业务对象 portal_agent
 */
@Data
@AutoMapper(target = PortalAgent.class, reverseConvertGenerate = false)
public class PortalAgentBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 智能体ID
     */
    @NotNull(message = "智能体ID不能为空", groups = {EditGroup.class})
    private Long agentId;

    /**
     * 名称
     */
    @NotBlank(message = "名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 100, message = "名称不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String name;

    /**
     * 分类（1智能客服 2营销文案 3办公助手 4研发助手 5数据分析 6政务服务 9其他）
     */
    private String category;

    /**
     * 图标地址或 Emoji
     */
    private String icon;

    /**
     * 简介
     */
    @Size(max = 1000, message = "简介不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String description;

    /**
     * 标签，逗号分隔
     */
    private String tags;

    /**
     * 应用地址（Dify 应用分享链接）
     */
    @Size(max = 500, message = "应用地址不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String appUrl;

    /**
     * 打开方式（1页面内嵌 2新窗口）
     */
    private String openMode;

    /**
     * 是否需要登录（Y是 N否）
     */
    private String needLogin;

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
