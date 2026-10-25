package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 成员主页表 portal_member，一个账号一行，主键就是用户ID
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_member")
public class PortalMember extends BaseEntity {

    /**
     * 用户ID
     */
    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;

    /**
     * 展示昵称
     */
    private String displayName;

    /**
     * 一句话介绍
     */
    private String bio;

    /**
     * 技能标签，逗号分隔
     */
    private String skills;

    /**
     * 主攻赛道（1校园生活 2数字城市 3文旅非遗 4商业变现）
     */
    private String track;

    /**
     * 个人链接
     */
    private String homepageUrl;

    /**
     * 是否公开学校名称（Y是 N否），只对已认证的成员生效
     */
    private String showSchool;

    /**
     * 状态（0正常 1已隐藏），运营可以隐藏违规主页
     */
    private String status;

    /**
     * 备注
     */
    private String remark;

}
