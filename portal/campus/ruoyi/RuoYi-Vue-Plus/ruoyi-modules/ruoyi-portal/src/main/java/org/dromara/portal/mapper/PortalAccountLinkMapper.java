package org.dromara.portal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.portal.domain.PortalAccountLink;

/**
 * 门户账号与公共 AI 平台账号的关联 数据层
 */
public interface PortalAccountLinkMapper extends BaseMapper<PortalAccountLink> {

    /**
     * 按手机号找本门户已有的账号（绑定过这个手机号，或账号名就是这个手机号），用于统一认证上线前注册的老账号
     */
    @Select("select user_id from sys_user where del_flag = '0' and (phone_number = #{phone} or user_name = #{phone})"
        + " order by (phone_number = #{phone}) desc, user_id limit 1")
    Long selectUserIdByPhone(@Param("phone") String phone);

}
