package org.dromara.portal.controller;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.bo.PortalComputeApplyBo;
import org.dromara.portal.domain.bo.PortalCooperationApplyBo;
import org.dromara.portal.domain.bo.PortalJobApplyBo;
import org.dromara.portal.domain.bo.PortalMemberBo;
import org.dromara.portal.domain.bo.PortalOpcApplyBo;
import org.dromara.portal.domain.bo.PortalStudentAuthBo;
import org.dromara.portal.domain.bo.PortalTaskSubmitBo;
import org.dromara.portal.domain.bo.PortalWorkBo;
import org.dromara.portal.domain.vo.PortalComputeApplyVo;
import org.dromara.portal.domain.vo.PortalCooperationApplyVo;
import org.dromara.portal.domain.vo.PortalJobApplyVo;
import org.dromara.portal.domain.vo.PortalJobVo;
import org.dromara.portal.domain.vo.PortalMemberVo;
import org.dromara.portal.domain.vo.PortalOpcApplyVo;
import org.dromara.portal.domain.vo.PortalStudentAuthVo;
import org.dromara.portal.domain.vo.PortalWorkVo;
import org.dromara.portal.service.IPortalComputeApplyService;
import org.dromara.portal.service.IPortalCooperationApplyService;
import org.dromara.portal.service.IPortalJobApplyService;
import org.dromara.portal.service.IPortalJobService;
import org.dromara.portal.service.IPortalMemberService;
import org.dromara.portal.service.IPortalOpcApplyService;
import org.dromara.portal.service.IPortalStudentAuthService;
import org.dromara.portal.service.IPortalWorkService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 门户用户接口（需要登录，不需要后台权限）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/user")
public class PortalUserController extends BaseController {

    private final IPortalComputeApplyService applyService;
    private final IPortalOpcApplyService opcApplyService;
    private final IPortalJobApplyService jobApplyService;
    private final IPortalCooperationApplyService cooperationApplyService;
    private final IPortalStudentAuthService studentAuthService;
    private final IPortalJobService jobService;
    private final IPortalMemberService memberService;
    private final IPortalWorkService workService;

    /**
     * 提交算力申请
     */
    @RepeatSubmit()
    @PostMapping("/computeApply")
    public R<Void> submitComputeApply(@Validated(AddGroup.class) @RequestBody PortalComputeApplyBo bo) {
        return applyService.submit(bo) ? R.ok("申请已提交，请等待审核") : R.fail("提交失败");
    }

    /**
     * 我的算力申请
     */
    @GetMapping("/computeApply/list")
    public R<PageResult<PortalComputeApplyVo>> myComputeApply(PageQuery pageQuery) {
        return R.ok(applyService.queryMyPage(LoginHelper.getUserId(), pageQuery));
    }

    /**
     * 取消自己待审核的算力申请
     */
    @PutMapping("/computeApply/{applyId}/cancel")
    public R<Void> cancelComputeApply(@PathVariable Long applyId) {
        return applyService.cancel(applyId, LoginHelper.getUserId()) ? R.ok() : R.fail();
    }

    /**
     * 提交 OPC 入驻申请
     */
    @RepeatSubmit()
    @PostMapping("/opcApply")
    public R<Void> submitOpcApply(@Validated(AddGroup.class) @RequestBody PortalOpcApplyBo bo) {
        return opcApplyService.submit(bo) ? R.ok("入驻申请已提交，请等待审核") : R.fail("提交失败");
    }

    /**
     * 我的入驻申请
     */
    @GetMapping("/opcApply/list")
    public R<PageResult<PortalOpcApplyVo>> myOpcApply(PageQuery pageQuery) {
        return R.ok(opcApplyService.queryMyPage(LoginHelper.getUserId(), pageQuery));
    }

    /**
     * 取消自己待审核的入驻申请
     */
    @PutMapping("/opcApply/{applyId}/cancel")
    public R<Void> cancelOpcApply(@PathVariable Long applyId) {
        return opcApplyService.cancel(applyId, LoginHelper.getUserId()) ? R.ok() : R.fail();
    }

    /**
     * 投递岗位 / 申请承接项目订单
     */
    @RepeatSubmit()
    @PostMapping("/jobApply")
    public R<Void> submitJobApply(@Validated(AddGroup.class) @RequestBody PortalJobApplyBo bo) {
        return jobApplyService.submit(bo) ? R.ok("投递成功，请留意处理结果") : R.fail("投递失败");
    }

    /**
     * 我的投递
     */
    @GetMapping("/jobApply/list")
    public R<PageResult<PortalJobApplyVo>> myJobApply(PageQuery pageQuery) {
        return R.ok(jobApplyService.queryMyPage(LoginHelper.getUserId(), pageQuery));
    }

    /**
     * 撤回自己未处理的投递
     */
    @PutMapping("/jobApply/{applyId}/cancel")
    public R<Void> cancelJobApply(@PathVariable Long applyId) {
        return jobApplyService.cancel(applyId, LoginHelper.getUserId()) ? R.ok() : R.fail();
    }

    /**
     * 提交合作意向 / 需求
     */
    @RepeatSubmit()
    @PostMapping("/cooperationApply")
    public R<Void> submitCooperationApply(@Validated(AddGroup.class) @RequestBody PortalCooperationApplyBo bo) {
        return cooperationApplyService.submit(bo) ? R.ok("提交成功，运营人员会尽快与你联系") : R.fail("提交失败");
    }

    /**
     * 我的合作申请
     */
    @GetMapping("/cooperationApply/list")
    public R<PageResult<PortalCooperationApplyVo>> myCooperationApply(PageQuery pageQuery) {
        return R.ok(cooperationApplyService.queryMyPage(LoginHelper.getUserId(), pageQuery));
    }

    /**
     * 取消自己待对接的合作申请
     */
    @PutMapping("/cooperationApply/{applyId}/cancel")
    public R<Void> cancelCooperationApply(@PathVariable Long applyId) {
        return cooperationApplyService.cancel(applyId, LoginHelper.getUserId()) ? R.ok() : R.fail();
    }

    /**
     * 我的学生认证（最近一次），没有提交过时 data 为空
     */
    @GetMapping("/studentAuth")
    public R<PortalStudentAuthVo> myStudentAuth() {
        return R.ok(studentAuthService.queryMine(LoginHelper.getUserId()));
    }

    /**
     * 提交学生认证
     */
    @RepeatSubmit()
    @PostMapping("/studentAuth")
    public R<Void> submitStudentAuth(@Validated(AddGroup.class) @RequestBody PortalStudentAuthBo bo) {
        return studentAuthService.submit(bo) ? R.ok("认证已提交，审核通过后会开通 AI 额度") : R.fail("提交失败");
    }

    /**
     * 撤回自己待审核的学生认证
     */
    @PutMapping("/studentAuth/{authId}/cancel")
    public R<Void> cancelStudentAuth(@PathVariable Long authId) {
        return studentAuthService.cancel(authId, LoginHelper.getUserId()) ? R.ok() : R.fail();
    }

    /**
     * 发布任务（进入待审核，通过后在任务广场上架）
     */
    @RepeatSubmit()
    @PostMapping("/task")
    public R<Void> submitTask(@Validated @RequestBody PortalTaskSubmitBo bo) {
        return jobService.submitTask(bo) ? R.ok("任务已提交，审核通过后会在任务广场上架") : R.fail("提交失败");
    }

    /**
     * 我发布的任务
     */
    @GetMapping("/task/list")
    public R<PageResult<PortalJobVo>> myTasks(PageQuery pageQuery) {
        return R.ok(jobService.queryMyTasks(LoginHelper.getUserId(), pageQuery));
    }

    /**
     * 撤回自己待审核的任务
     */
    @PutMapping("/task/{jobId}/cancel")
    public R<Void> cancelTask(@PathVariable Long jobId) {
        return jobService.cancelTask(jobId, LoginHelper.getUserId()) ? R.ok() : R.fail();
    }

    /**
     * 我的主页资料
     */
    @GetMapping("/profile")
    public R<PortalMemberVo> myProfile() {
        return R.ok(memberService.queryMine(LoginHelper.getUserId()));
    }

    /**
     * 保存我的主页资料
     */
    @RepeatSubmit()
    @PutMapping("/profile")
    public R<Void> saveProfile(@Validated @RequestBody PortalMemberBo bo) {
        return memberService.saveMine(bo) ? R.ok("主页已保存") : R.fail("保存失败");
    }

    /**
     * 我的作品
     */
    @GetMapping("/work/list")
    public R<PageResult<PortalWorkVo>> myWorks(PageQuery pageQuery) {
        return R.ok(workService.queryMyPage(LoginHelper.getUserId(), pageQuery));
    }

    /**
     * 提交作品（审核通过后公开）
     */
    @RepeatSubmit()
    @PostMapping("/work")
    public R<Void> submitWork(@Validated(AddGroup.class) @RequestBody PortalWorkBo bo) {
        return workService.submit(bo) ? R.ok("作品已提交，审核通过后会出现在你的主页") : R.fail("提交失败");
    }

    /**
     * 修改自己的作品（改完重新审核）
     */
    @RepeatSubmit()
    @PutMapping("/work")
    public R<Void> updateWork(@Validated(EditGroup.class) @RequestBody PortalWorkBo bo) {
        return workService.updateMine(bo, LoginHelper.getUserId()) ? R.ok("已保存，重新审核通过后公开") : R.fail("保存失败");
    }

    /**
     * 删除自己的作品
     */
    @DeleteMapping("/work/{workId}")
    public R<Void> deleteWork(@PathVariable Long workId) {
        return workService.deleteMine(workId, LoginHelper.getUserId()) ? R.ok() : R.fail();
    }

}
