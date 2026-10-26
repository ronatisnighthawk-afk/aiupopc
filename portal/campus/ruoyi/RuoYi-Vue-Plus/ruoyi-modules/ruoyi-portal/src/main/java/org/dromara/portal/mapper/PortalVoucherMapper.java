package org.dromara.portal.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.portal.domain.PortalVoucher;
import org.dromara.portal.domain.vo.PortalVoucherVo;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 用户的券 数据层
 */
public interface PortalVoucherMapper extends BaseMapperPlus<PortalVoucher, PortalVoucherVo> {

    /**
     * 有可用券、且已到期的持券人
     */
    @Select("select distinct user_id from portal_voucher where status = '0' and expire_time <= #{now}")
    List<Long> selectUsersWithDue(@Param("now") LocalDateTime now);

    /**
     * 有可用模型券的持券人（每小时记一次账，券剩余和报表里的「使用」跟得上）
     */
    @Select("select distinct user_id from portal_voucher where status = '0' and voucher_type = '1'")
    List<Long> selectUsersWithModelVouchers();

    /**
     * 当前没用完的券：按版本、券种汇总剩余金额和人数（券补报表的「期末未使用」）
     */
    @Select("<script>select edition, voucher_type as voucherType, ifnull(sum(remain_amount), 0) as remainAmount,"
        + " count(distinct user_id) as remainUsers from portal_voucher where status = '0'"
        + "<if test='edition != null'> and edition = #{edition}</if>"
        + " group by edition, voucher_type</script>")
    List<Map<String, Object>> selectRemainSummary(@Param("edition") String edition);

    /**
     * 当前没用完的券合计（人数按人去重）
     */
    @Select("<script>select ifnull(sum(remain_amount), 0) as remainAmount, count(distinct user_id) as remainUsers"
        + " from portal_voucher where status = '0'<if test='edition != null'> and edition = #{edition}</if></script>")
    Map<String, Object> selectRemainOverall(@Param("edition") String edition);

    /**
     * 持券人的账号与手机号（后台列表展示用）
     */
    @Select("<script>select user_id as userId, user_name as userName, nick_name as nickName, phone_number as phone from sys_user"
        + " where user_id in <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Map<String, Object>> selectUserBriefs(@Param("ids") List<Long> ids);

}
