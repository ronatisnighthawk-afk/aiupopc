package org.dromara.portal.domain.vo;

import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated;
import org.apache.fesod.sheet.annotation.ExcelProperty;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 券补报表的一行：某个版本、某个券种在时间段内的发放 / 使用 / 作废（金额单位元），以及当前还没用完的
 */
@Data
@ExcelIgnoreUnannotated
public class PortalVoucherReportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 版本（park / edu / ai；合计行为 all）
     */
    private String edition;

    @ExcelProperty(value = "版本")
    private String editionLabel;

    /**
     * 券种（1模型券 2算力券；按版本合计时为空）
     */
    private String voucherType;

    @ExcelProperty(value = "券种")
    private String voucherTypeLabel;

    @ExcelProperty(value = "发放金额（元）")
    private BigDecimal issueAmount = BigDecimal.ZERO;

    @ExcelProperty(value = "发放张数")
    private Long issueCount = 0L;

    @ExcelProperty(value = "发放人数")
    private Long issueUsers = 0L;

    @ExcelProperty(value = "使用金额（元）")
    private BigDecimal useAmount = BigDecimal.ZERO;

    @ExcelProperty(value = "使用人数")
    private Long useUsers = 0L;

    @ExcelProperty(value = "作废金额（元）")
    private BigDecimal voidAmount = BigDecimal.ZERO;

    @ExcelProperty(value = "作废人数")
    private Long voidUsers = 0L;

    @ExcelProperty(value = "当前未使用（元）")
    private BigDecimal remainAmount = BigDecimal.ZERO;

    @ExcelProperty(value = "当前持券人数")
    private Long remainUsers = 0L;

}
