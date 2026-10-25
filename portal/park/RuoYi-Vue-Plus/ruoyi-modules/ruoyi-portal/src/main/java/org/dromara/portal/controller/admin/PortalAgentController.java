package org.dromara.portal.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.bo.PortalAgentBo;
import org.dromara.portal.domain.vo.PortalAgentVo;
import org.dromara.portal.service.IPortalAgentService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

/**
 * 门户管理 - 智能体广场
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/agent")
public class PortalAgentController extends BaseController {

    private final IPortalAgentService agentService;

    /**
     * 分页查询智能体
     */
    @SaCheckPermission("portal:agent:list")
    @GetMapping("/list")
    public R<PageResult<PortalAgentVo>> list(PortalAgentBo bo, PageQuery pageQuery) {
        return R.ok(agentService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询智能体详情
     */
    @SaCheckPermission("portal:agent:query")
    @GetMapping("/{agentId}")
    public R<PortalAgentVo> getInfo(@PathVariable Long agentId) {
        return R.ok(agentService.queryById(agentId));
    }

    /**
     * 新增智能体
     */
    @SaCheckPermission("portal:agent:add")
    @Log(title = "智能体广场", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody PortalAgentBo bo) {
        return agentService.insertByBo(bo) ? R.ok() : R.fail();
    }

    /**
     * 修改智能体
     */
    @SaCheckPermission("portal:agent:edit")
    @Log(title = "智能体广场", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody PortalAgentBo bo) {
        return agentService.updateByBo(bo) ? R.ok() : R.fail();
    }

    /**
     * 删除智能体
     */
    @SaCheckPermission("portal:agent:remove")
    @Log(title = "智能体广场", businessType = BusinessType.DELETE)
    @DeleteMapping("/{agentIds}")
    public R<Void> remove(@PathVariable Long[] agentIds) {
        return agentService.deleteByIds(Arrays.asList(agentIds)) ? R.ok() : R.fail();
    }

}
