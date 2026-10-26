package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.excel.annotation.ExcelDictFormat;
import org.dromara.common.excel.convert.ExcelDictConvert;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.portal.domain.PortalVoucher;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户的券视图对象 portal_voucher（后台列表、导出和用户钱包共用；给用户看时去掉内部字段）
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = PortalVoucher.class)
public class PortalVoucherVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ExcelProperty(value = "券ID")
    private Long voucherId;

    @ExcelProperty(value = "持券人ID")
    private Long userId;

    /**
     * 持券人账号（后台展示）
     */
    @ExcelProperty(value = "持券人账号")
    private String userName;

    /**
     * 持券人手机号（后台展示）
     */
    @ExcelProperty(value = "手机号")
    private String phone;

    @ExcelProperty(value = "券种", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "portal_voucher_type")
    private String voucherType;

    @ExcelProperty(value = "券名称")
    private String voucherName;

    @ExcelProperty(value = "面值（元）")
    private BigDecimal amount;

    private Long quota;

    private Long remainQuota;

    @ExcelProperty(value = "剩余（元）")
    private BigDecimal remainAmount;

    private String scopeNote;

    @ExcelProperty(value = "状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "portal_voucher_status")
    private String status;

    @ExcelProperty(value = "到期时间")
    private LocalDateTime expireTime;

    @ExcelProperty(value = "发放方式", converter = ExcelDictConvert.class)
    @ExcelDictFormat(readConverterExp = "auto=审核通过自动发放,batch=批量发放")
    private String source;

    @ExcelProperty(value = "记入版本", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "portal_voucher_edition")
    private String edition;

    private Long ruleId;

    @ExcelProperty(value = "批次号")
    private String batchNo;

    @ExcelProperty(value = "来源")
    private String refKey;

    private Long voidQuota;

    @ExcelProperty(value = "作废金额（元）")
    private BigDecimal voidAmount;

    @ExcelProperty(value = "作废时间")
    private LocalDateTime voidTime;

    @ExcelProperty(value = "备注")
    private String remark;

    private Long createBy;

    /**
     * 发放人（自动发放为空）
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "createBy")
    private String createByName;

    @ExcelProperty(value = "发放时间")
    private LocalDateTime createTime;

}
