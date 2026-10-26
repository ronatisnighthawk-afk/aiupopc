package org.dromara.portal.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.vo.PortalApplyCenterVo;
import org.dromara.portal.service.IPortalApplyCenterService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 申请中心：AI 办公咨询、算力申请、采购与合作、入驻申请 / 学生认证统一看状态、去跟进。
 * 前三类在 ai-ops 各自的页面处理；入驻、学生认证的审核仍在各门户后台做，门户把摘要推过来。
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/applyCenter")
public class PortalApplyCenterController extends BaseController {

    private final IPortalApplyCenterService applyCenterService;

    /**
     * 分页查询
     *
     * @param kind    类型（office / compute / coop / settle / student），空为全部
     * @param stage   处理阶段（todo / doing / done / closed），空为全部
     * @param source  来源（ai / park / edu），空为全部
     * @param keyword 标题、单位、电话
     */
    @SaCheckPermission("portal:applyCenter:list")
    @GetMapping("/list")
    public R<PageResult<PortalApplyCenterVo>> list(String kind, String stage, String source, String keyword, PageQuery pageQuery) {
        return R.ok(applyCenterService.queryPage(kind, stage, source, keyword, pageQuery));
    }

    /**
     * 各类型、各处理阶段的数量
     */
    @SaCheckPermission("portal:applyCenter:list")
    @GetMapping("/counts")
    public R<Map<String, Map<String, Long>>> counts() {
        return R.ok(applyCenterService.stageCounts());
    }

}
