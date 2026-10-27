package org.dromara.portal.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.portal.domain.PortalMessage;
import org.dromara.portal.domain.PortalVoucher;
import org.dromara.portal.domain.vo.PortalMessageVo;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 站内消息 数据层
 */
public interface PortalMessageMapper extends BaseMapperPlus<PortalMessage, PortalMessageVo> {

    /**
     * 该提醒「快到期」的券：可用、还有剩余、在 until 之前到期，而且有效期比提醒窗口长（短期券的到账消息里已经写了到期日），
     * 还没提醒过的（每张券只提醒一次）
     */
    @Select("select v.* from portal_voucher v where v.status = '0' and v.remain_amount > 0"
        + " and v.expire_time > #{now} and v.expire_time <= #{until}"
        + " and v.expire_time > date_add(v.create_time, interval #{days} day)"
        + " and not exists (select 1 from portal_message m where m.user_id = v.user_id"
        + " and m.ref_key = concat('voucher:', v.voucher_id, ':expiring'))"
        + " order by v.expire_time limit 500")
    List<PortalVoucher> selectExpiringVouchers(@Param("now") LocalDateTime now, @Param("until") LocalDateTime until, @Param("days") int days);

    /**
     * 消息对应的短信状态（后台列表展示）
     */
    @Select("<script>select message_id as messageId, status from portal_sms_log where message_id in"
        + " <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Map<String, Object>> selectSmsStatus(@Param("ids") List<Long> ids);

}
