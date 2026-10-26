package org.dromara.portal.controller;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.vo.PortalApplyCenterVo;
import org.dromara.portal.platform.AigcClient;
import org.dromara.portal.platform.PlatformClient;
import org.dromara.portal.service.IPortalApplyCenterService;
import org.dromara.portal.service.impl.PortalWalletService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 公共 AI 平台「我的」：钱包与券、我的申请、我的作品（AIGC）。一个人一个钱包、一个「我的」，
 * 园区版、校园版门户的个人中心只放社区内容，钱包相关都跳到这里。
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/user")
public class PortalWalletController extends BaseController {

    private final PlatformClient platform;
    private final PortalWalletService walletService;
    private final IPortalApplyCenterService applyCenterService;
    private final AigcClient aigc;

    /**
     * 我的钱包：Token 余额、券余额、券列表（含到期日）。先扣券、后扣余额，到期没用完的作废
     */
    @GetMapping("/wallet")
    public R<Map<String, Object>> wallet() {
        requirePlatform();
        return R.ok(walletService.wallet(LoginHelper.getUserId()));
    }

    /**
     * 我的申请：AI 办公咨询、算力申请、采购与合作、各门户的入驻申请 / 学生认证，合在一起按时间倒序
     *
     * @param kind 类型（office / compute / coop / settle / student），空为全部
     */
    @GetMapping("/apply/mine")
    public R<PageResult<PortalApplyCenterVo>> myApplies(String kind, PageQuery pageQuery) {
        requirePlatform();
        return R.ok(applyCenterService.queryMine(LoginHelper.getUserId(), kind, pageQuery));
    }

    /**
     * 我的作品：在 AIGC 创作平台生成的作品（封面、状态、发布到作品展厅的进度）
     */
    @GetMapping("/works")
    public R<Map<String, Object>> myWorks() {
        requirePlatform();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("studioUrl", aigc.publicUrl());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> job : aigc.works(LoginHelper.getUserId(), 60)) {
            Map<String, Object> row = new LinkedHashMap<>(job);
            // 作品文件都在 AIGC 的公网地址下
            for (String key : List.of("poster_url", "video_url")) {
                String url = Objects.toString(row.get(key), "");
                if (url.startsWith("/")) {
                    row.put(key, aigc.publicUrl() + url);
                }
            }
            rows.add(row);
        }
        data.put("works", rows);
        return R.ok(data);
    }

    private void requirePlatform() {
        if (platform.isRemote()) {
            throw new ServiceException("钱包、申请和作品在 AIupOPC AI 平台「我的」统一管理");
        }
    }

}
