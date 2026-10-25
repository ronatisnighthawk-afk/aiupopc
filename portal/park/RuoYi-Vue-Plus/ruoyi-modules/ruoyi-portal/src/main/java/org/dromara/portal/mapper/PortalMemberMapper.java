package org.dromara.portal.mapper;

import org.apache.ibatis.annotations.Select;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.portal.domain.PortalMember;
import org.dromara.portal.domain.vo.PortalMemberVo;

/**
 * 成员主页 数据层
 */
public interface PortalMemberMapper extends BaseMapperPlus<PortalMember, PortalMemberVo> {

    /**
     * 正常状态的注册账号数（不含超级管理员）
     */
    @Select("select count(*) from sys_user where del_flag = '0' and status = '0' and user_name <> 'admin'")
    long countActiveUsers();

}
