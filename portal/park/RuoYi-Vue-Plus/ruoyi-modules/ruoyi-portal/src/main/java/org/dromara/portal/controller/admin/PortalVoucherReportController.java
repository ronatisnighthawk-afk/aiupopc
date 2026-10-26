package org.dromara.portal.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.excel.utils.ExcelBuilder;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.vo.PortalVoucherReportVo;
import org.dromara.portal.service.IPortalVoucherService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * 钱包与券补 - 券补报表：按版本、时间段统计发放 / 使用 / 作废的金额和人数（第三步「补贴核算」的底子）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/voucherReport")
public class PortalVoucherReportController extends BaseController {

    private final IPortalVoucherService voucherService;

    /**
     * 报表（默认本月 1 日到今天）
     *
     * @param startDate 开始日期 yyyy-MM-dd（含）
     * @param endDate   结束日期 yyyy-MM-dd（含）
     * @param edition   版本（park / edu / ai），空为全部
     */
    @SaCheckPermission("portal:voucherReport:list")
    @GetMapping("/list")
    public R<List<PortalVoucherReportVo>> list(String startDate, String endDate, String edition) {
        return R.ok(report(startDate, endDate, edition));
    }

    /**
     * 导出报表
     */
    @SaCheckPermission("portal:voucherReport:export")
    @Log(title = "券补报表", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(String startDate, String endDate, String edition, HttpServletResponse response) {
        ExcelBuilder.of(report(startDate, endDate, edition), PortalVoucherReportVo.class).sheetName("券补报表").toResponse(response);
    }

    private List<PortalVoucherReportVo> report(String startDate, String endDate, String edition) {
        LocalDate today = LocalDate.now();
        try {
            LocalDate start = StringUtils.isBlank(startDate) ? today.withDayOfMonth(1) : LocalDate.parse(startDate.trim());
            LocalDate end = StringUtils.isBlank(endDate) ? today : LocalDate.parse(endDate.trim());
            return voucherService.report(start, end, edition);
        } catch (DateTimeParseException e) {
            throw new ServiceException("日期格式应为 yyyy-MM-dd");
        }
    }

}
