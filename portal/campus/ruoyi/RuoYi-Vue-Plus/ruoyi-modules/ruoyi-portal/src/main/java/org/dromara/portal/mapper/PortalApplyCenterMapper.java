package org.dromara.portal.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.portal.domain.vo.PortalApplyCenterVo;

import java.util.List;

/**
 * 申请中心：AI 办公咨询、算力申请、采购与合作、门户推来的入驻申请 / 学生认证，合成一张表看（只读）。
 * <p>
 * 处理阶段（stage）把四类各自的状态归成：todo 待处理、doing 跟进中、done 已办结、closed 已关闭。
 */
@Mapper
public interface PortalApplyCenterMapper {

    /**
     * 平台用户：平台自己的用户提交时就是提交人；门户转来的写了 platform_user_id（统一认证关联了才有）
     */
    String UNION = "select 'office' as kind, lead_id as ref_id, lead_type as sub_type, product_name as title, company_name as applicant,"
        + " contact_name, contact_phone, status, follow_note as note, source_host, ext_source as source, create_time as submit_time,"
        + " follow_time as handle_time, ifnull(platform_user_id, case when ext_source is null then create_by end) as platform_user_id,"
        + " case status when '0' then 'todo' when '1' then 'doing' when '4' then 'closed' else 'done' end as stage"
        + " from portal_office_lead"
        + " union all"
        + " select 'compute', apply_id, null, concat(compute_name, ' × ', ifnull(quantity, 1), ' 台 / ', ifnull(duration_months, 1), ' 个月'), company_name,"
        + " contact_name, contact_phone, status, audit_remark, source_host, ext_source, create_time, audit_time,"
        + " ifnull(platform_user_id, case when ext_source is null then create_by end),"
        + " case status when '0' then 'todo' when '1' then 'done' else 'closed' end"
        + " from portal_compute_apply"
        + " union all"
        + " select 'coop', apply_id, coop_type, left(ifnull(content, ''), 60), org_name, contact_name, contact_phone, status, audit_remark,"
        + " null, null, create_time, audit_time, create_by,"
        + " case status when '0' then 'todo' when '1' then 'done' else 'closed' end"
        + " from portal_cooperation_apply"
        + " union all"
        + " select apply_kind, summary_id, null, title, applicant, null, contact_phone, status, audit_remark, null, source, submit_time, audit_time,"
        + " platform_user_id,"
        + " case status when '0' then 'todo' when '1' then 'done' else 'closed' end"
        + " from portal_apply_summary";

    String WHERE = "<where>"
        + "<if test='kind != null'> and t.kind = #{kind}</if>"
        + "<if test='stage != null'> and t.stage = #{stage}</if>"
        + "<if test='source != null and source == \"ai\"'> and t.source is null</if>"
        + "<if test='source != null and source != \"ai\"'> and t.source = #{source}</if>"
        + "<if test='keyword != null'> and (t.title like concat('%', #{keyword}, '%') or t.applicant like concat('%', #{keyword}, '%')"
        + " or t.contact_phone like concat('%', #{keyword}, '%'))</if>"
        + "<if test='platformUserId != null'> and t.platform_user_id = #{platformUserId}</if>"
        + "</where>";

    @Select("<script>select t.kind, t.ref_id as refId, t.sub_type as subType, t.title, t.applicant, t.contact_name as contactName,"
        + " t.contact_phone as contactPhone, t.status, t.note, t.source_host as sourceHost, t.source, t.submit_time as submitTime,"
        + " t.handle_time as handleTime, t.platform_user_id as platformUserId, t.stage"
        + " from (" + UNION + ") t " + WHERE
        + " order by t.submit_time desc limit #{offset}, #{size}</script>")
    List<PortalApplyCenterVo> selectPage(@Param("kind") String kind, @Param("stage") String stage, @Param("source") String source,
                                         @Param("keyword") String keyword, @Param("platformUserId") Long platformUserId,
                                         @Param("offset") long offset, @Param("size") long size);

    @Select("<script>select count(*) from (" + UNION + ") t " + WHERE + "</script>")
    long selectCount(@Param("kind") String kind, @Param("stage") String stage, @Param("source") String source,
                     @Param("keyword") String keyword, @Param("platformUserId") Long platformUserId);

    /**
     * 各类型、各处理阶段的数量（申请中心顶部的计数）
     */
    @Select("select t.kind, t.stage, count(*) as n from (" + UNION + ") t group by t.kind, t.stage")
    List<java.util.Map<String, Object>> selectStageCounts();

}
