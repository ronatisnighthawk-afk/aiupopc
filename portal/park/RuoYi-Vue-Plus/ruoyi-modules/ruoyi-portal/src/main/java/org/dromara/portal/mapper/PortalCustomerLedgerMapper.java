package org.dromara.portal.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 客户日/月账本：兑换入账、券流水，以及 new-api 用户到平台用户的对照。
 * <p>
 * 兑换码若 used_source 非空，used_by 是门户本地用户，经 portal_user_site 映射到平台 user_id；映射不上的不计入。
 */
@Mapper
public interface PortalCustomerLedgerMapper {

    /**
     * 已使用兑换码按平台用户、周期汇总面值（元）。pattern 为 MySQL date_format 格式（%Y-%m-%d 或 %Y-%m）
     */
    @Select("""
        <script>
        select t.user_id as userId, t.period as period, sum(t.amount) as amount
        from (
            select case when c.used_source is null or c.used_source = '' then c.used_by else s.user_id end as user_id,
                   date_format(c.used_time, #{pattern}) as period,
                   c.amount as amount
            from portal_redeem_code c
            left join (
                select site, ext_user_id, min(user_id) as user_id
                from portal_user_site
                where ext_user_id is not null
                group by site, ext_user_id
            ) s on s.site = c.used_source and s.ext_user_id = c.used_by
            where c.status = '1'
              and c.used_time &gt;= #{start}
              and c.used_time &lt; #{end}
        ) t
        where t.user_id is not null
        <if test="userId != null"> and t.user_id = #{userId}</if>
        group by t.user_id, t.period
        </script>
        """)
    List<Map<String, Object>> selectRedeem(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end,
                                            @Param("pattern") String pattern, @Param("userId") Long userId);

    /**
     * 券流水：issue 入账，use 模型券摊销，deduct 算力券抵扣。金额取 log.amount（元）
     */
    @Select("""
        <script>
        select user_id as userId,
               date_format(create_time, #{pattern}) as period,
               ifnull(sum(case when event_type = 'issue' then amount else 0 end), 0) as issueAmount,
               ifnull(sum(case when event_type = 'use' then amount else 0 end), 0) as useAmount,
               ifnull(sum(case when event_type = 'deduct' then amount else 0 end), 0) as deductAmount
        from portal_voucher_log
        where create_time &gt;= #{start}
          and create_time &lt; #{end}
          and event_type in ('issue', 'use', 'deduct')
        <if test="userId != null"> and user_id = #{userId}</if>
        group by user_id, date_format(create_time, #{pattern})
        </script>
        """)
    List<Map<String, Object>> selectVoucher(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end,
                                             @Param("pattern") String pattern, @Param("userId") Long userId);

    /**
     * 平台用户对应的 Token 超市账号。指定用户时只取这一行
     */
    @Select("""
        <script>
        select user_id as userId, newapi_user_id as newapiUserId
        from portal_newapi_account
        <if test="userId != null"> where user_id = #{userId}</if>
        </script>
        """)
    List<Map<String, Object>> selectNewapiLinks(@Param("userId") Long userId);

}
