package org.dromara.portal.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.vo.PortalCockpitVo;
import org.dromara.portal.domain.vo.PortalStatsVo;
import org.dromara.portal.service.IPortalCockpitService;
import org.dromara.portal.service.IPortalStatsService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 门户管理 - 运营总览
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/stats")
public class PortalStatsController extends BaseController {

    private final IPortalStatsService statsService;
    private final IPortalCockpitService cockpitService;

    /**
     * 待办事项与内容概览
     */
    @SaCheckPermission("portal:stats:query")
    @GetMapping("/overview")
    public R<PortalStatsVo> overview() {
        return R.ok(statsService.overview());
    }

    /**
     * 运营监测驾驶舱
     */
    @SaCheckPermission("portal:stats:query")
    @GetMapping("/cockpit")
    public R<PortalCockpitVo> cockpit() {
        return R.ok(cockpitService.cockpit());
    }

}
