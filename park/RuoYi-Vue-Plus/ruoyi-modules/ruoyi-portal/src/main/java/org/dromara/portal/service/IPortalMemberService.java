package org.dromara.portal.service;

import org.dromara.portal.domain.bo.PortalMemberBo;
import org.dromara.portal.domain.vo.PortalMemberVo;

import java.util.Collection;
import java.util.Map;

/**
 * 成员主页 服务层
 */
public interface IPortalMemberService {

    /**
     * 公开主页；主页被隐藏、或这个人什么都没有时返回 null
     */
    PortalMemberVo queryPublic(Long userId);

    /**
     * 自己的主页（还没建过时返回默认值）
     */
    PortalMemberVo queryMine(Long userId);

    /**
     * 保存自己的主页
     */
    Boolean saveMine(PortalMemberBo bo);

    /**
     * 批量取昵称，没设置或被隐藏的显示为「社区成员」
     */
    Map<Long, String> queryDisplayNames(Collection<Long> userIds);

}
