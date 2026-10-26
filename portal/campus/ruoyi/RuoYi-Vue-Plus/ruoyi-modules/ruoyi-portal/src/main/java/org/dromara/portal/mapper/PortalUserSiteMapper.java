package org.dromara.portal.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 平台用户进入过哪些门户（portal_user_site）、按版本或手机号找发券对象 数据层
 */
@Mapper
public interface PortalUserSiteMapper {

    /**
     * 记下平台用户进入过这个门户；已有的刷新最近时间，门户本地用户ID有了就补上
     */
    @Insert("insert into portal_user_site (user_id, site, ext_user_id, first_time, last_time) values (#{userId}, #{site}, #{extUserId}, now(), now())"
        + " on duplicate key update last_time = now(), ext_user_id = ifnull(values(ext_user_id), ext_user_id)")
    int touch(@Param("userId") Long userId, @Param("site") String site, @Param("extUserId") Long extUserId);

    /**
     * 公共 AI 平台的全部用户：账号正常、用手机号注册的（运营后台账号不算）
     */
    @Select("select user_id from sys_user where del_flag = '0' and status = '0' and user_id <> 1"
        + " and user_name regexp '^1[3-9][0-9]{9}$' order by user_id")
    List<Long> selectPlatformUsers();

    /**
     * 进入过某个门户的平台用户（账号正常）
     */
    @Select("select s.user_id from portal_user_site s join sys_user u on u.user_id = s.user_id"
        + " where s.site = #{site} and u.del_flag = '0' and u.status = '0' order by s.user_id")
    List<Long> selectSiteUsers(@Param("site") String site);

    /**
     * 某个门户里审核通过的入驻 / 学生认证对应的平台用户（账号正常）
     */
    @Select("select distinct a.platform_user_id from portal_apply_summary a join sys_user u on u.user_id = a.platform_user_id"
        + " where a.source = #{site} and a.apply_kind = #{kind} and a.status = '1' and u.del_flag = '0' and u.status = '0'"
        + " order by a.platform_user_id")
    List<Long> selectApprovedUsers(@Param("site") String site, @Param("kind") String kind);

    /**
     * 按手机号找平台用户（绑定的手机号或账号名就是手机号）
     */
    @Select("<script>select user_id as userId, phone_number as phone, user_name as userName from sys_user"
        + " where del_flag = '0' and status = '0' and (phone_number in"
        + " <foreach collection='phones' item='p' open='(' separator=',' close=')'>#{p}</foreach>"
        + " or user_name in <foreach collection='phones' item='p' open='(' separator=',' close=')'>#{p}</foreach>)</script>")
    List<Map<String, Object>> selectByPhones(@Param("phones") List<String> phones);

    /**
     * 发券对象的预览信息：账号、昵称、手机号，以及进入过哪些门户
     */
    @Select("<script>select u.user_id as userId, u.user_name as userName, u.nick_name as nickName, u.phone_number as phone,"
        + " (select group_concat(s.site order by s.site) from portal_user_site s where s.user_id = u.user_id) as sites"
        + " from sys_user u where u.user_id in <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
        + " order by u.user_id</script>")
    List<Map<String, Object>> selectPreview(@Param("ids") List<Long> ids);

}
