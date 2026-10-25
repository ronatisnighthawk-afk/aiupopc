package org.dromara.portal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.portal.domain.PortalNewapiAccount;

import java.util.Map;

/**
 * 门户用户的 Token 平台账号 数据层
 */
public interface PortalNewapiAccountMapper extends BaseMapper<PortalNewapiAccount> {

    /**
     * 门户账号的基本信息（登录名、昵称、手机号），单点登录时带给子系统
     */
    @Select("select user_name as userName, nick_name as nickName, phone_number as phoneNumber from sys_user"
        + " where user_id = #{userId} and del_flag = '0' and status = '0'")
    Map<String, Object> selectUserBrief(@Param("userId") Long userId);

}
