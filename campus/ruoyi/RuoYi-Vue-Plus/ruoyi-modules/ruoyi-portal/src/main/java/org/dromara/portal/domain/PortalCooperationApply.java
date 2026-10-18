package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDateTime;

/**
 * 合作申请表 portal_cooperation_apply
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_cooperation_apply")
public class PortalCooperationApply extends BaseEntity {

    /**
     * 申请ID
     */
    @TableId(value = "apply_id")
    private Long applyId;

    /**
     * 合作类型（1算力合作 2模型合作 3智能体/应用入驻 4场景与项目订单 5校企人才共育 6投融资合作 7需求与帮助 9其他）
     */
    private String coopType;

    /**
     * 单位名称
     */
    private String orgName;

    /**
     * 联系人
     */
    private String contactName;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 电子邮箱
     */
    private String email;

    /**
     * 合作内容 / 需求描述
     */
    private String content;

    /**
     * 状态（0待对接 1已对接 2已关闭 3已取消）
     */
    private String status;

    /**
     * 处理意见
     */
    private String auditRemark;

    /**
     * 处理人
     */
    private Long auditBy;

    /**
     * 处理时间
     */
    private LocalDateTime auditTime;

    /**
     * 备注
     */
    private String remark;

}
