package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.portal.domain.PortalWork;
import org.dromara.portal.domain.bo.PortalWorkBo;
import org.dromara.portal.domain.vo.PortalWorkVo;
import org.dromara.portal.mapper.PortalWorkMapper;
import org.dromara.portal.service.IPortalMemberService;
import org.dromara.portal.service.IPortalStudentAuthService;
import org.dromara.portal.service.IPortalWorkService;
import org.dromara.portal.utils.PortalTextUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 成员作品 服务层实现
 * <p>
 * 先审后发：新作品和改过的作品都要重新审核，通过后才出现在公开页面。
 * 说明按纯文本保存，门户用文本方式渲染，不经过 v-html。
 */
@RequiredArgsConstructor
@Service
public class PortalWorkServiceImpl implements IPortalWorkService {

    private static final String PENDING = "0";
    private static final String PASSED = "1";
    private static final String REJECTED = "2";
    private static final String TAKEN_DOWN = "3";
    private static final String SOURCE_AIGC = "aigc";

    /**
     * 同一个人最多同时有几件作品在审核中，防止刷屏
     */
    private static final int MAX_PENDING = 5;

    private final PortalWorkMapper baseMapper;
    private final IPortalMemberService memberService;
    private final IPortalStudentAuthService studentAuthService;

    @Override
    public PageResult<PortalWorkVo> queryPageList(PortalWorkBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalWork> lqw = new LambdaQueryWrapper<PortalWork>()
            .like(StringUtils.isNotBlank(bo.getTitle()), PortalWork::getTitle, bo.getTitle())
            .eq(StringUtils.isNotBlank(bo.getWorkType()), PortalWork::getWorkType, bo.getWorkType())
            .eq(StringUtils.isNotBlank(bo.getTrack()), PortalWork::getTrack, bo.getTrack())
            .eq(StringUtils.isNotBlank(bo.getAuditStatus()), PortalWork::getAuditStatus, bo.getAuditStatus())
            .eq(bo.getUserId() != null, PortalWork::getCreateBy, bo.getUserId())
            // 待审核的排在最前面
            .orderByAsc(PortalWork::getAuditStatus)
            .orderByDesc(PortalWork::getUpdateTime);
        Page<PortalWorkVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        page.getRecords().forEach(vo -> vo.setDescription(null));
        fillAuthors(page.getRecords());
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public PortalWorkVo queryById(Long workId) {
        PortalWorkVo vo = baseMapper.selectVoById(workId);
        if (vo != null) {
            fillAuthors(List.of(vo));
        }
        return vo;
    }

    @Override
    public Boolean deleteByIds(Collection<Long> ids) {
        return baseMapper.deleteByIds(ids) > 0;
    }

    @Override
    public Boolean audit(Long workId, String status, String auditRemark) {
        PortalWork work = baseMapper.selectById(workId);
        if (work == null) {
            throw new ServiceException("作品不存在");
        }
        boolean review = PENDING.equals(work.getAuditStatus()) && (PASSED.equals(status) || REJECTED.equals(status));
        boolean takeDown = PASSED.equals(work.getAuditStatus()) && TAKEN_DOWN.equals(status);
        if (!review && !takeDown) {
            throw new ServiceException("待审核的作品只能通过或驳回，已通过的作品只能下架");
        }
        if (!PASSED.equals(status) && StringUtils.isBlank(auditRemark)) {
            throw new ServiceException("驳回或下架时请写明原因，作者会看到");
        }
        PortalWork update = new PortalWork();
        update.setWorkId(workId);
        update.setAuditStatus(status);
        update.setAuditRemark(auditRemark);
        update.setAuditBy(LoginHelper.getUserId());
        update.setAuditTime(LocalDateTime.now());
        return baseMapper.updateById(update) > 0;
    }

    @Override
    public PageResult<PortalWorkVo> queryPublishedPage(PortalWorkBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalWork> lqw = new LambdaQueryWrapper<PortalWork>()
            .eq(PortalWork::getAuditStatus, PASSED)
            .eq(StringUtils.isNotBlank(bo.getWorkType()), PortalWork::getWorkType, bo.getWorkType())
            .eq(StringUtils.isNotBlank(bo.getTrack()), PortalWork::getTrack, bo.getTrack())
            .eq(bo.getUserId() != null, PortalWork::getCreateBy, bo.getUserId())
            .orderByAsc(PortalWork::getSort)
            .orderByDesc(PortalWork::getAuditTime);
        Page<PortalWorkVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        page.getRecords().forEach(vo -> {
            vo.setDescription(null);
            hideAudit(vo);
        });
        fillAuthors(page.getRecords());
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public PortalWorkVo queryPublishedDetail(Long workId) {
        PortalWork work = baseMapper.selectOne(new LambdaQueryWrapper<PortalWork>()
            .eq(PortalWork::getWorkId, workId)
            .eq(PortalWork::getAuditStatus, PASSED));
        if (work == null) {
            return null;
        }
        baseMapper.update(null, new LambdaUpdateWrapper<PortalWork>()
            .setSql("view_count = ifnull(view_count, 0) + 1")
            .eq(PortalWork::getWorkId, workId));
        PortalWorkVo vo = MapstructUtils.convert(work, PortalWorkVo.class);
        hideAudit(vo);
        fillAuthors(List.of(vo));
        return vo;
    }

    @Override
    public PageResult<PortalWorkVo> queryMyPage(Long userId, PageQuery pageQuery) {
        Page<PortalWorkVo> page = baseMapper.selectVoPage(pageQuery.build(), new LambdaQueryWrapper<PortalWork>()
            .eq(PortalWork::getCreateBy, userId)
            .orderByDesc(PortalWork::getCreateTime));
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public Boolean submit(PortalWorkBo bo) {
        Long userId = LoginHelper.getUserId();
        long pending = baseMapper.selectCount(new LambdaQueryWrapper<PortalWork>()
            .eq(PortalWork::getCreateBy, userId)
            .eq(PortalWork::getAuditStatus, PENDING));
        if (pending >= MAX_PENDING) {
            throw new ServiceException("你已有 " + MAX_PENDING + " 件作品在审核中，等审核完再提交新的吧");
        }
        PortalWork work = new PortalWork();
        applyEditable(work, bo);
        work.setAuditStatus(PENDING);
        work.setViewCount(0);
        work.setSort(99);
        return baseMapper.insert(work) > 0;
    }

    @Override
    public Boolean updateMine(PortalWorkBo bo, Long userId) {
        PortalWork work = baseMapper.selectById(bo.getWorkId());
        if (work == null || !Objects.equals(work.getCreateBy(), userId)) {
            throw new ServiceException("作品不存在");
        }
        if (TAKEN_DOWN.equals(work.getAuditStatus())) {
            throw new ServiceException("这件作品已被下架，不能再修改，如有疑问请联系社区运营");
        }
        requireOwnWork(work);
        PortalWork edited = new PortalWork();
        applyEditable(edited, bo);
        // 改过的作品要重新审核；显式赋值，清空的标签和赛道要真的清掉
        return baseMapper.update(new PortalWork(), new LambdaUpdateWrapper<PortalWork>()
            .set(PortalWork::getTitle, edited.getTitle())
            .set(PortalWork::getWorkType, edited.getWorkType())
            .set(PortalWork::getTrack, edited.getTrack())
            .set(PortalWork::getLinkUrl, edited.getLinkUrl())
            .set(PortalWork::getDescription, edited.getDescription())
            .set(PortalWork::getTags, edited.getTags())
            .set(PortalWork::getAuditStatus, PENDING)
            .set(PortalWork::getAuditRemark, null)
            .eq(PortalWork::getWorkId, bo.getWorkId())) > 0;
    }

    @Override
    public Boolean deleteMine(Long workId, Long userId) {
        PortalWork work = baseMapper.selectById(workId);
        if (work == null || !Objects.equals(work.getCreateBy(), userId)) {
            throw new ServiceException("作品不存在");
        }
        requireOwnWork(work);
        return baseMapper.deleteById(workId) > 0;
    }

    /**
     * 从 AIGC 同步来的作品由 AIGC 管：在那边撤回发布，这里会跟着下架
     */
    private static void requireOwnWork(PortalWork work) {
        if (SOURCE_AIGC.equals(work.getSource())) {
            throw new ServiceException("这件作品来自 AIGC 创作平台，请在 AIGC「我的作品」里修改或撤回发布");
        }
    }

    @Override
    public Long syncAigcWork(Long authorId, AigcWork aigc) {
        if (StringUtils.isBlank(aigc.jobId())) {
            throw new ServiceException("作品编号不能为空");
        }
        PortalWork old = baseMapper.selectOne(new LambdaQueryWrapper<PortalWork>()
            .eq(PortalWork::getSource, SOURCE_AIGC)
            .eq(PortalWork::getSourceRef, aigc.jobId()));
        LocalDateTime now = LocalDateTime.now();
        if ("withdraw".equals(aigc.action())) {
            if (old == null) {
                return null;
            }
            baseMapper.update(null, new LambdaUpdateWrapper<PortalWork>()
                .eq(PortalWork::getWorkId, old.getWorkId())
                .set(PortalWork::getAuditStatus, TAKEN_DOWN)
                .set(PortalWork::getAuditRemark, StringUtils.substring(StringUtils.blankToDefault(aigc.note(), "已在 AIGC 创作平台撤回发布"), 0, 500))
                .set(PortalWork::getAuditTime, now));
            return old.getWorkId();
        }
        for (String url : new String[]{aigc.pageUrl(), aigc.coverUrl(), aigc.mediaUrl()}) {
            if (StringUtils.isNotBlank(url) && !PortalTextUtils.isHttpUrl(url)) {
                throw new ServiceException("作品地址不正确");
            }
        }
        String prompt = StringUtils.trimToEmpty(aigc.prompt());
        String title = StringUtils.isNotBlank(aigc.title()) ? aigc.title().strip()
            : prompt.isEmpty() ? "AIGC 视频作品" : prompt.length() > 30 ? prompt.substring(0, 30) + "…" : prompt;
        PortalWork work = old != null ? old : new PortalWork();
        work.setTitle(StringUtils.substring(title, 0, 60));
        work.setWorkType("1");
        work.setLinkUrl(StringUtils.substring(aigc.pageUrl(), 0, 500));
        // 显式标识（《人工智能生成合成内容标识办法》）：说明里写明由 AI 生成
        work.setDescription(StringUtils.substring((prompt.isEmpty() ? "" : prompt + "\n\n")
            + "本作品由 AIupOPC AIGC 创作平台使用 AI 生成（" + StringUtils.blankToDefault(aigc.modeLabel(), "视频生成") + "）。", 0, 2000));
        work.setTags(StringUtils.substring("AI 生成" + (StringUtils.isBlank(aigc.modeLabel()) ? "" : "," + aigc.modeLabel()), 0, 120));
        work.setAuditStatus(PASSED);
        work.setAuditRemark("AIGC 创作平台审核通过");
        work.setAuditTime(now);
        work.setSource(SOURCE_AIGC);
        work.setSourceRef(aigc.jobId());
        work.setCoverUrl(StringUtils.substring(aigc.coverUrl(), 0, 500));
        work.setMediaUrl(StringUtils.substring(aigc.mediaUrl(), 0, 500));
        if (old == null) {
            work.setCreateBy(authorId);
            work.setViewCount(0);
            work.setSort(99);
            baseMapper.insert(work);
        } else {
            baseMapper.updateById(work);
        }
        return work.getWorkId();
    }

    /**
     * 成员能改的字段：统一清洗、校验链接
     */
    private static void applyEditable(PortalWork work, PortalWorkBo bo) {
        String link = bo.getLinkUrl() == null ? "" : bo.getLinkUrl().strip();
        if (!PortalTextUtils.isHttpUrl(link)) {
            throw new ServiceException("作品链接要以 http:// 或 https:// 开头");
        }
        work.setTitle(bo.getTitle().strip());
        work.setWorkType(bo.getWorkType());
        work.setTrack(PortalTextUtils.trimToNull(bo.getTrack()));
        work.setLinkUrl(link);
        work.setDescription(bo.getDescription().strip());
        work.setTags(PortalTextUtils.trimToNull(bo.getTags()));
    }

    /**
     * 补上作者昵称和认证标识（昵称来自成员主页，不用登录账号）
     */
    private void fillAuthors(List<PortalWorkVo> list) {
        if (list.isEmpty()) {
            return;
        }
        Set<Long> ids = list.stream().map(PortalWorkVo::getCreateBy).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> names = memberService.queryDisplayNames(ids);
        Set<Long> verified = studentAuthService.filterVerified(ids);
        list.forEach(vo -> {
            vo.setAuthorName(names.getOrDefault(vo.getCreateBy(), PortalMemberServiceImpl.DEFAULT_NAME));
            vo.setAuthorVerified(verified.contains(vo.getCreateBy()));
        });
    }

    /**
     * 公开接口不返回审核信息
     */
    private static void hideAudit(PortalWorkVo vo) {
        vo.setAuditRemark(null);
        vo.setAuditBy(null);
    }

}
