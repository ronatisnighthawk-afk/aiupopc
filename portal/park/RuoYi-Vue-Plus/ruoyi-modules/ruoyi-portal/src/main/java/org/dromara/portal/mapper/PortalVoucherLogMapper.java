package org.dromara.portal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.portal.domain.PortalVoucherLog;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 券流水 数据层
 */
public interface PortalVoucherLogMapper extends BaseMapper<PortalVoucherLog> {

    String COLUMNS = " ifnull(sum(case when event_type = 'issue' then amount end), 0) as issueAmount,"
        + " count(case when event_type = 'issue' then 1 end) as issueCount,"
        + " count(distinct case when event_type = 'issue' then user_id end) as issueUsers,"
        + " ifnull(sum(case when event_type in ('use', 'deduct') then amount end), 0) as useAmount,"
        + " count(distinct case when event_type in ('use', 'deduct') then user_id end) as useUsers,"
        + " ifnull(sum(case when event_type = 'void' then amount end), 0) as voidAmount,"
        + " count(distinct case when event_type = 'void' then user_id end) as voidUsers"
        + " from portal_voucher_log where create_time &gt;= #{start} and create_time &lt; #{end}"
        + "<if test='edition != null'> and edition = #{edition}</if>";

    /**
     * 券补报表：时间段内按版本、券种汇总发放 / 使用（模型券用量与算力券抵扣）/ 作废的金额和人数
     */
    @Select("<script>select edition, voucher_type as voucherType," + COLUMNS
        + " group by edition, voucher_type order by edition, voucher_type</script>")
    List<Map<String, Object>> selectSummary(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end,
                                            @Param("edition") String edition);

    /**
     * 合计行：人数按人去重（同一个人在不同版本、券种都有时只算一次）
     */
    @Select("<script>select" + COLUMNS + "</script>")
    Map<String, Object> selectOverall(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end,
                                      @Param("edition") String edition);

}
