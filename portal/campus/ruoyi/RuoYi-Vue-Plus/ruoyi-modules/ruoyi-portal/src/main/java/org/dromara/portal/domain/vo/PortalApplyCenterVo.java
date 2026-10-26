package org.dromara.portal.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 申请中心的一行：四类申请归一成同样的字段
 */
@Data
public class PortalApplyCenterVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 类型（office AI 办公咨询 / compute 算力申请 / coop 采购与合作 / settle 入驻申请 / student 学生认证）
     */
    private String kind;

    /**
     * 该类型自己的记录ID（入驻、学生认证为平台摘要ID）
     */
    private Long refId;

    /**
     * 子类型（AI 办公：1申请试用 2采购咨询；采购与合作：合作类型）
     */
    private String subType;

    private String title;

    /**
     * 单位 / 申请人
     */
    private String applicant;

    private String contactName;

    private String contactPhone;

    /**
     * 该类型自己的状态值（各类型的字典不同）
     */
    private String status;

    /**
     * 处理阶段（todo 待处理 / doing 跟进中 / done 已办结 / closed 已关闭）
     */
    private String stage;

    /**
     * 最近的跟进记录或审核意见
     */
    private String note;

    /**
     * 提交时访问的站点
     */
    private String sourceHost;

    /**
     * 来源版本（park / edu，空为公共 AI 平台）
     */
    private String source;

    private LocalDateTime submitTime;

    private LocalDateTime handleTime;

    private Long platformUserId;

    /**
     * 入驻、学生认证：门户里的申请ID（在门户后台处理时定位用）
     */
    private Long extApplyId;

    /**
     * 入驻、学生认证：自动发券结果
     */
    private String voucherNote;

}
