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
import org.dromara.portal.domain.PortalJob;
import org.dromara.portal.domain.bo.PortalJobBo;
import org.dromara.portal.domain.bo.PortalTaskSubmitBo;
import org.dromara.portal.domain.vo.PortalJobVo;
import org.dromara.portal.mapper.PortalJobMapper;
import org.dromara.portal.service.IPortalJobService;
import org.dromara.portal.utils.PortalTextUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * 门户任务（岗位、实习与项目订单）服务层实现
 * <p>
 * 任务有两个来源：后台直接录入（审核状态直接是通过），以及门户用户发布（先待审核，通过后上架）。
 * 公开接口只返回「已上架且审核通过」的任务，并去掉发布人和联系方式。
 */
@RequiredArgsConstructor
@Service
public class PortalJobServiceImpl implements IPortalJobService {

    private static final String ON_SHELF = "0";
    private static final String OFF_SHELF = "1";

    private static final String AUDIT_PENDING = "0";
    private static final String AUDIT_PASSED = "1";
    private static final String AUDIT_REJECTED = "2";
    private static final String AUDIT_CANCELED = "3";

    /**
     * 同一个用户最多同时有几条待审核的任务，防止刷屏
     */
    private static final int MAX_PENDING_TASKS = 3;

    private final PortalJobMapper baseMapper;

    @Override
    public PageResult<PortalJobVo> queryPageList(PortalJobBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalJob> lqw = new LambdaQueryWrapper<PortalJob>()
            .like(StringUtils.isNotBlank(bo.getTitle()), PortalJob::getTitle, bo.getTitle())
            .like(StringUtils.isNotBlank(bo.getCompany()), PortalJob::getCompany, bo.getCompany())
            .eq(StringUtils.isNotBlank(bo.getJobType()), PortalJob::getJobType, bo.getJobType())
            .eq(StringUtils.isNotBlank(bo.getCategory()), PortalJob::getCategory, bo.getCategory())
            .eq(StringUtils.isNotBlank(bo.getTrack()), PortalJob::getTrack, bo.getTrack())
            .eq(StringUtils.isNotBlank(bo.getStatus()), PortalJob::getStatus, bo.getStatus())
            .eq(StringUtils.isNotBlank(bo.getAuditStatus()), PortalJob::getAuditStatus, bo.getAuditStatus())
            // 待审核的排在最前面，方便运营处理
            .orderByAsc(PortalJob::getAuditStatus)
            .orderByAsc(PortalJob::getSort)
            .orderByDesc(PortalJob::getPublishTime);
        Page<PortalJobVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return toPageWithoutDescription(page);
    }

    @Override
    public PortalJobVo queryById(Long jobId) {
        return baseMapper.selectVoById(jobId);
    }

    @Override
    public Boolean insertByBo(PortalJobBo bo) {
        PortalJob add = MapstructUtils.convert(bo, PortalJob.class);
        if (add.getPublishTime() == null) {
            add.setPublishTime(LocalDateTime.now());
        }
        add.setPublisherId(null);
        add.setAuditStatus(AUDIT_PASSED);
        add.setAuditRemark(null);
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setJobId(add.getJobId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(PortalJobBo bo) {
        PortalJob update = MapstructUtils.convert(bo, PortalJob.class);
        // 审核结果只能走审核接口改
        update.setAuditStatus(null);
        update.setAuditRemark(null);
        update.setPublisherId(null);
        return baseMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteByIds(Collection<Long> ids) {
        return baseMapper.deleteByIds(ids) > 0;
    }

    @Override
    public Boolean auditTask(Long jobId, String status, String auditRemark) {
        if (!AUDIT_PASSED.equals(status) && !AUDIT_REJECTED.equals(status)) {
            throw new ServiceException("审核结果只能是通过或驳回");
        }
        if (AUDIT_REJECTED.equals(status) && StringUtils.isBlank(auditRemark)) {
            throw new ServiceException("驳回时请写明原因，方便发布方修改后重新提交");
        }
        PortalJob job = baseMapper.selectById(jobId);
        if (job == null) {
            throw new ServiceException("任务不存在");
        }
        if (!AUDIT_PENDING.equals(job.getAuditStatus())) {
            throw new ServiceException("该任务已处理，不能重复审核");
        }
        PortalJob update = new PortalJob();
        update.setJobId(jobId);
        update.setAuditStatus(status);
        update.setAuditRemark(auditRemark);
        if (AUDIT_PASSED.equals(status)) {
            update.setStatus(ON_SHELF);
            update.setPublishTime(LocalDateTime.now());
        }
        return baseMapper.updateById(update) > 0;
    }

    @Override
    public PageResult<PortalJobVo> queryPublishedPage(PortalJobBo bo, String keyword, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalJob> lqw = publishedQuery()
            .eq(StringUtils.isNotBlank(bo.getJobType()), PortalJob::getJobType, bo.getJobType())
            .eq(StringUtils.isNotBlank(bo.getCategory()), PortalJob::getCategory, bo.getCategory())
            .eq(StringUtils.isNotBlank(bo.getTrack()), PortalJob::getTrack, bo.getTrack())
            .and(StringUtils.isNotBlank(keyword), w -> w
                .like(PortalJob::getTitle, keyword)
                .or().like(PortalJob::getCompany, keyword)
                .or().like(PortalJob::getTags, keyword))
            .orderByDesc(PortalJob::getIsRecommend)
            .orderByAsc(PortalJob::getSort)
            .orderByDesc(PortalJob::getPublishTime);
        Page<PortalJobVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        page.getRecords().forEach(PortalJobServiceImpl::hideInternal);
        return toPageWithoutDescription(page);
    }

    @Override
    public PortalJobVo queryPublishedDetail(Long jobId) {
        PortalJob job = baseMapper.selectOne(publishedQuery().eq(PortalJob::getJobId, jobId));
        if (job == null) {
            return null;
        }
        baseMapper.update(null, new LambdaUpdateWrapper<PortalJob>()
            .setSql("view_count = ifnull(view_count, 0) + 1")
            .eq(PortalJob::getJobId, jobId));
        PortalJobVo vo = MapstructUtils.convert(job, PortalJobVo.class);
        hideInternal(vo);
        return vo;
    }

    @Override
    public List<PortalJobVo> queryRecommend(int limit) {
        List<PortalJobVo> list = baseMapper.selectVoList(publishedQuery()
            .orderByDesc(PortalJob::getIsRecommend)
            .orderByAsc(PortalJob::getSort)
            .orderByDesc(PortalJob::getPublishTime)
            .last("limit " + limit));
        list.forEach(vo -> {
            vo.setDescription(null);
            hideInternal(vo);
        });
        return list;
    }

    @Override
    public Boolean submitTask(PortalTaskSubmitBo bo) {
        Long userId = LoginHelper.getUserId();
        long pending = baseMapper.selectCount(new LambdaQueryWrapper<PortalJob>()
            .eq(PortalJob::getPublisherId, userId)
            .eq(PortalJob::getAuditStatus, AUDIT_PENDING));
        if (pending >= MAX_PENDING_TASKS) {
            throw new ServiceException("你已有 " + MAX_PENDING_TASKS + " 条任务在审核中，等审核完再发布新的吧");
        }
        PortalJob job = new PortalJob();
        job.setTitle(bo.getTitle().strip());
        job.setCompany(bo.getCompany().strip());
        job.setJobType(bo.getJobType());
        job.setTrack(StringUtils.isBlank(bo.getTrack()) ? null : bo.getTrack());
        job.setSalary(StringUtils.isBlank(bo.getSalary()) ? "面议" : bo.getSalary().strip());
        job.setCity(StringUtils.isBlank(bo.getCity()) ? "线上交付" : bo.getCity().strip());
        job.setHeadcount(bo.getHeadcount() == null ? 1 : bo.getHeadcount());
        job.setDeadline(bo.getDeadline());
        job.setTags(StringUtils.isBlank(bo.getTags()) ? null : bo.getTags().strip());
        job.setDescription(PortalTextUtils.toSafeHtml(bo.getDescription()));
        job.setContactInfo(bo.getContactInfo().strip());
        job.setEducation("不限");
        job.setExperience("不限");
        job.setCategory("9");
        job.setIsRecommend("N");
        job.setSort(99);
        job.setViewCount(0);
        job.setPublisherId(userId);
        // 审核通过前不上架
        job.setStatus(OFF_SHELF);
        job.setAuditStatus(AUDIT_PENDING);
        return baseMapper.insert(job) > 0;
    }

    @Override
    public PageResult<PortalJobVo> queryMyTasks(Long userId, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalJob> lqw = new LambdaQueryWrapper<PortalJob>()
            .eq(PortalJob::getPublisherId, userId)
            .orderByDesc(PortalJob::getCreateTime);
        Page<PortalJobVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return toPageWithoutDescription(page);
    }

    @Override
    public Boolean cancelTask(Long jobId, Long userId) {
        PortalJob job = baseMapper.selectById(jobId);
        if (job == null || !Objects.equals(job.getPublisherId(), userId)) {
            throw new ServiceException("任务不存在");
        }
        if (!AUDIT_PENDING.equals(job.getAuditStatus())) {
            throw new ServiceException("只有待审核的任务可以撤回，已上架的任务请联系社区运营下架");
        }
        PortalJob update = new PortalJob();
        update.setJobId(jobId);
        update.setAuditStatus(AUDIT_CANCELED);
        return baseMapper.updateById(update) > 0;
    }

    /**
     * 公开查询的基础条件：已上架且审核通过
     */
    private static LambdaQueryWrapper<PortalJob> publishedQuery() {
        return new LambdaQueryWrapper<PortalJob>()
            .eq(PortalJob::getStatus, ON_SHELF)
            .eq(PortalJob::getAuditStatus, AUDIT_PASSED);
    }

    /**
     * 公开接口不返回发布人、联系方式和审核意见
     */
    private static void hideInternal(PortalJobVo vo) {
        vo.setPublisherId(null);
        vo.setContactInfo(null);
        vo.setAuditRemark(null);
    }

    private PageResult<PortalJobVo> toPageWithoutDescription(Page<PortalJobVo> page) {
        page.getRecords().forEach(vo -> vo.setDescription(null));
        return PageResult.build(page.getRecords(), page.getTotal());
    }

}
