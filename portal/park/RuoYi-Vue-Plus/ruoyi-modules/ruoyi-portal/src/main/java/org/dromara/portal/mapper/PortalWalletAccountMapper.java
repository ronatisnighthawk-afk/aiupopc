package org.dromara.portal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.portal.domain.PortalWalletAccount;

/**
 * 钱包记账水位 数据层
 */
public interface PortalWalletAccountMapper extends BaseMapper<PortalWalletAccount> {

    /**
     * 第一次记账时建水位：之前的用量不摊到任何券上（已有的不动）
     */
    @Insert("insert ignore into portal_wallet_account (user_id, newapi_user_id, used_quota_seen, create_time, update_time)"
        + " values (#{userId}, #{newapiUserId}, #{usedQuota}, now(), now())")
    int insertIgnore(@Param("userId") Long userId, @Param("newapiUserId") Long newapiUserId, @Param("usedQuota") long usedQuota);

    /**
     * 锁住这个人的钱包（同一时间只有一笔记账：发券、记用量、作废、抵扣）
     */
    @Select("select user_id, newapi_user_id, used_quota_seen, create_time, update_time from portal_wallet_account"
        + " where user_id = #{userId} for update")
    PortalWalletAccount lockById(@Param("userId") Long userId);

}
