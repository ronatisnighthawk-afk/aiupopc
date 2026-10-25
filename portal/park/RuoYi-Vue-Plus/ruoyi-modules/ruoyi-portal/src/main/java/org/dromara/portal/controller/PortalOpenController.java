package org.dromara.portal.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.bo.PortalComputeBo;
import org.dromara.portal.domain.bo.PortalJobBo;
import org.dromara.portal.domain.bo.PortalModelBo;
import org.dromara.portal.domain.bo.PortalWorkBo;
import org.dromara.portal.domain.vo.PortalAgentVo;
import org.dromara.portal.domain.vo.PortalComputeVo;
import org.dromara.portal.domain.vo.PortalJobVo;
import org.dromara.portal.domain.vo.PortalMemberVo;
import org.dromara.portal.domain.vo.PortalModelVo;
import org.dromara.portal.domain.vo.PortalNewsVo;
import org.dromara.portal.domain.vo.PortalPublicStatsVo;
import org.dromara.portal.domain.vo.PortalWorkVo;
import org.dromara.portal.platform.PlatformClient;
import org.dromara.portal.service.IPortalAgentService;
import org.dromara.portal.service.IPortalComputeService;
import org.dromara.portal.service.IPortalJobService;
import org.dromara.portal.service.IPortalMemberService;
import org.dromara.portal.service.IPortalModelService;
import org.dromara.portal.service.IPortalNewsService;
import org.dromara.portal.service.IPortalStatsService;
import org.dromara.portal.service.IPortalWorkService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.type.TypeReference;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 门户公开接口（无需登录），只返回已上架的内容
 * <p>
 * 模型、智能体、算力目录由公共 AI 平台统一维护：园区版、校园版门户 nginx 把 model/agent/compute 接口直接转到平台，
 * 首页聚合数据里的这三项由这里向平台取。
 */
@SaIgnore
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/open")
public class PortalOpenController extends BaseController {

    private final IPortalNewsService newsService;
    private final IPortalModelService modelService;
    private final IPortalAgentService agentService;
    private final IPortalComputeService computeService;
    private final IPortalJobService jobService;
    private final IPortalMemberService memberService;
    private final IPortalWorkService workService;
    private final PlatformClient platform;
    private final IPortalStatsService statsService;

    /**
     * 首页聚合数据：推荐模型、智能体、算力资源、需求和最新资讯
     */
    @GetMapping("/home")
    public R<Map<String, Object>> home() {
        Map<String, Object> data = new LinkedHashMap<>();
        if (platform.isRemote()) {
            // 园区版、校园版：模型、智能体、算力目录只在公共 AI 平台维护一份，从平台的首页数据里取
            Map<String, Object> remote = platformCatalog();
            data.put("models", remote.getOrDefault("models", List.of()));
            data.put("agents", remote.getOrDefault("agents", List.of()));
            data.put("computes", remote.getOrDefault("computes", List.of()));
        } else {
            data.put("models", modelService.queryRecommend(8));
            data.put("agents", agentService.queryRecommend(8));
            data.put("computes", computeService.queryRecommend(6));
        }
        data.put("news", newsService.queryLatest(6));
        data.put("jobs", jobService.queryRecommend(6));
        return R.ok(data);
    }

    /**
     * 社区运行数据（首页与关于页展示，只有计数）
     */
    @GetMapping("/stats")
    public R<PortalPublicStatsVo> stats() {
        return R.ok(statsService.publicStats());
    }

    /**
     * 平台首页数据里的目录部分；平台暂时不可用时返回空，门户首页的其他内容照常显示
     */
    private Map<String, Object> platformCatalog() {
        try {
            Map<String, Object> remote = platform.get("/portal/open/home", null, new TypeReference<Map<String, Object>>() {
            });
            return remote == null ? Map.of() : remote;
        } catch (Exception e) {
            log.warn("读取公共 AI 平台的目录失败：{}", e.getMessage());
            return Map.of();
        }
    }

    /**
     * 资讯列表
     */
    @GetMapping("/news/list")
    public R<PageResult<PortalNewsVo>> newsList(String category, PageQuery pageQuery) {
        return R.ok(newsService.queryPublishedPage(category, pageQuery));
    }

    /**
     * 资讯详情
     */
    @GetMapping("/news/{newsId}")
    public R<PortalNewsVo> newsDetail(@PathVariable Long newsId) {
        PortalNewsVo vo = newsService.queryPublishedDetail(newsId);
        return vo == null ? R.fail("资讯不存在或已下架") : R.ok(vo);
    }

    /**
     * 模型列表
     */
    @GetMapping("/model/list")
    public R<List<PortalModelVo>> modelList(PortalModelBo bo, String keyword) {
        return R.ok(modelService.queryOnShelfList(bo, keyword));
    }

    /**
     * 模型详情
     */
    @GetMapping("/model/{modelId}")
    public R<PortalModelVo> modelDetail(@PathVariable Long modelId) {
        PortalModelVo vo = modelService.queryOnShelfById(modelId);
        return vo == null ? R.fail("模型不存在或已下架") : R.ok(vo);
    }

    /**
     * 智能体列表
     */
    @GetMapping("/agent/list")
    public R<List<PortalAgentVo>> agentList(String category, String keyword) {
        return R.ok(agentService.queryOnShelfList(category, keyword));
    }

    /**
     * 智能体详情
     */
    @GetMapping("/agent/{agentId}")
    public R<PortalAgentVo> agentDetail(@PathVariable Long agentId) {
        PortalAgentVo vo = agentService.queryOnShelfDetail(agentId);
        return vo == null ? R.fail("智能体不存在或已下架") : R.ok(vo);
    }

    /**
     * 算力资源列表
     */
    @GetMapping("/compute/list")
    public R<List<PortalComputeVo>> computeList(PortalComputeBo bo, String keyword) {
        return R.ok(computeService.queryOnShelfList(bo, keyword));
    }

    /**
     * 算力资源详情
     */
    @GetMapping("/compute/{computeId}")
    public R<PortalComputeVo> computeDetail(@PathVariable Long computeId) {
        PortalComputeVo vo = computeService.queryOnShelfById(computeId);
        return vo == null ? R.fail("算力资源不存在或已下架") : R.ok(vo);
    }

    /**
     * 供需大厅需求列表
     */
    @GetMapping("/job/list")
    public R<PageResult<PortalJobVo>> jobList(PortalJobBo bo, String keyword, PageQuery pageQuery) {
        return R.ok(jobService.queryPublishedPage(bo, keyword, pageQuery));
    }

    /**
     * 需求详情
     */
    @GetMapping("/job/{jobId}")
    public R<PortalJobVo> jobDetail(@PathVariable Long jobId) {
        PortalJobVo vo = jobService.queryPublishedDetail(jobId);
        return vo == null ? R.fail("需求不存在或已下线") : R.ok(vo);
    }

    /**
     * 成员公开主页
     */
    @GetMapping("/member/{userId}")
    public R<PortalMemberVo> member(@PathVariable Long userId) {
        PortalMemberVo vo = memberService.queryPublic(userId);
        return vo == null ? R.fail("这个主页不存在或已隐藏") : R.ok(vo);
    }

    /**
     * 作品展厅（可按方向、类型、作者筛选）
     */
    @GetMapping("/work/list")
    public R<PageResult<PortalWorkVo>> workList(PortalWorkBo bo, PageQuery pageQuery) {
        return R.ok(workService.queryPublishedPage(bo, pageQuery));
    }

    /**
     * 作品详情
     */
    @GetMapping("/work/{workId}")
    public R<PortalWorkVo> workDetail(@PathVariable Long workId) {
        PortalWorkVo vo = workService.queryPublishedDetail(workId);
        return vo == null ? R.fail("作品不存在或已下架") : R.ok(vo);
    }

}
