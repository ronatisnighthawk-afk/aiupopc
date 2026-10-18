package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 门户智能体表 portal_agent
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_agent")
public class PortalAgent extends BaseEntity {

    /**
     * 智能体ID
     */
    @TableId(value = "agent_id")
    private Long agentId;

    /**
     * 名称
     */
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
    private String description;

    /**
     * 标签，逗号分隔
     */
    private String tags;

    /**
     * 应用地址（Dify 应用分享链接）
     */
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
