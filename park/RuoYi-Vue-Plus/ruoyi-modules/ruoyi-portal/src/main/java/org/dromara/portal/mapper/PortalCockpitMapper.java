package org.dromara.portal.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.portal.domain.vo.PortalCockpitVo.Event;
import org.dromara.portal.domain.vo.PortalCockpitVo.NameValue;

import java.time.LocalDate;
import java.util.List;

/**
 * 运营监测驾驶舱 统计查询（只读）
 */
public interface PortalCockpitMapper {

    @Select("select industry as name, count(*) as value from portal_opc_apply where status = '1' group by industry order by value desc")
    List<NameValue> industryDist();

    @Select("select entity_type as name, count(*) as value from portal_opc_apply where status = '1' group by entity_type order by value desc")
    List<NameValue> entityDist();

    @Select("select settle_type as name, count(*) as value from portal_opc_apply where status = '1' group by settle_type order by value desc")
    List<NameValue> settleTypeDist();

    /**
     * 起始日期之后每天新增的入驻（按审核通过时间）
     */
    @Select("select date_format(audit_time, '%Y-%m-%d') as name, count(*) as value from portal_opc_apply "
        + "where status = '1' and audit_time >= #{start} group by date_format(audit_time, '%Y-%m-%d')")
    List<NameValue> settleDaily(@Param("start") LocalDate start);

    /**
     * 起始日期之前已入驻的数量（累计曲线的起点）
     */
    @Select("select count(*) from portal_opc_apply where status = '1' and (audit_time is null or audit_time < #{start})")
    long settledBefore(@Param("start") LocalDate start);

    @Select("select job_type as name, count(*) as value from portal_job where status = '0' and audit_status = '1' group by job_type order by value desc")
    List<NameValue> demandTypeDist();

    @Select("select track as name, count(*) as value from portal_job where status = '0' and audit_status = '1' and track is not null "
        + "group by track order by value desc")
    List<NameValue> demandTrackDist();

    @Select("select coop_type as name, count(*) as value from portal_cooperation_apply where status <> '3' group by coop_type order by value desc")
    List<NameValue> serviceTypeDist();

    @Select("select status as name, count(*) as value from portal_cooperation_apply where status <> '3' group by status")
    List<NameValue> serviceStatusDist();

    @Select("select status as name, count(*) as value from portal_job_apply group by status")
    List<NameValue> matchStatusDist();

    /**
     * 最新动态：入驻申请、承接报名、服务申请、需求发布各取最近几条
     */
    @Select("""
        select * from (
          (select create_time as time, '入驻申请' as type, coalesce(nullif(company_name, ''), project_name) as text, status as tag
             from portal_opc_apply order by create_time desc limit 6)
          union all
          (select create_time, '承接报名', job_title, status from portal_job_apply order by create_time desc limit 6)
          union all
          (select create_time, '服务申请', org_name, coop_type from portal_cooperation_apply order by create_time desc limit 6)
          union all
          (select publish_time, '需求发布', concat(company, '：', title), job_type
             from portal_job where audit_status = '1' and status = '0' order by publish_time desc limit 6)
        ) t order by time desc limit 14
        """)
    List<Event> latestEvents();

}
