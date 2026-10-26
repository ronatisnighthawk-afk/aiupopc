package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalWorkBo;
import org.dromara.portal.domain.vo.PortalWorkVo;

import java.util.Collection;

/**
 * 成员作品 服务层
 */
public interface IPortalWorkService {

    /**
     * 后台分页查询作品
     */
    PageResult<PortalWorkVo> queryPageList(PortalWorkBo bo, PageQuery pageQuery);

    /**
     * 后台查询作品详情
     */
    PortalWorkVo queryById(Long workId);

    /**
     * 后台批量删除作品
     */
    Boolean deleteByIds(Collection<Long> ids);

    /**
     * 后台审核作品
     *
     * @param status 1通过 2驳回（待审核的作品）；3下架（已通过的作品）
     */
    Boolean audit(Long workId, String status, String auditRemark);

    /**
     * 公开作品列表（不含说明）
     */
    PageResult<PortalWorkVo> queryPublishedPage(PortalWorkBo bo, PageQuery pageQuery);

    /**
     * 公开作品详情，并累加浏览量
     */
    PortalWorkVo queryPublishedDetail(Long workId);

    /**
     * 我的作品
     */
    PageResult<PortalWorkVo> queryMyPage(Long userId, PageQuery pageQuery);

    /**
     * 提交作品，进入待审核
     */
    Boolean submit(PortalWorkBo bo);

    /**
     * 修改自己的作品，改完重新审核
     */
    Boolean updateMine(PortalWorkBo bo, Long userId);

    /**
     * 删除自己的作品
     */
    Boolean deleteMine(Long workId, Long userId);

    /**
     * AIGC 创作平台审核通过的作品同步进作品展厅（来源 aigc，直接公开），或在作者撤回、平台撤下时下架。返回作品ID
     *
     * @param authorId 本门户里的作者（用户ID）
     */
    Long syncAigcWork(Long authorId, AigcWork work);

    /**
     * AIGC 作品
     *
     * @param jobId     AIGC 作品ID
     * @param action    publish 公开 / withdraw 下架
     * @param title     作品名称（AIGC 没有标题时用提示词开头）
     * @param prompt    提示词（作品说明）
     * @param modeLabel 创作方式（文生视频等）
     * @param pageUrl   AIGC 作品页地址（「打开作品」）
     * @param coverUrl  封面图地址
     * @param mediaUrl  视频地址
     * @param note      下架原因
     */
    record AigcWork(String jobId, String action, String title, String prompt, String modeLabel,
                    String pageUrl, String coverUrl, String mediaUrl, String note) {
    }

}
