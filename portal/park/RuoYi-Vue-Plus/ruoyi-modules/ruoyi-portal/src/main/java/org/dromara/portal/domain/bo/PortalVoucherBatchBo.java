package org.dromara.portal.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 批量发券：选券种和发放对象，先预览（返回预览令牌），再用令牌确认
 */
@Data
public class PortalVoucherBatchBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 按哪条券种发（面值、有效期、用途取它当前的设置）
     */
    @NotNull(message = "请选择券种")
    private Long ruleId;

    /**
     * 发放对象（edition 按版本 phones 按手机号名单）
     */
    @NotBlank(message = "请选择发放对象")
    @Pattern(regexp = "^(edition|phones)$", message = "发放对象不正确")
    private String targetType;

    /**
     * 按版本发时的版本（park 园区版 / edu 校园版 / ai AI 平台全部用户）
     */
    @Pattern(regexp = "^$|^(park|edu|ai)$", message = "版本不正确")
    private String targetEdition;

    /**
     * 按版本发时只发已入驻（园区版）/ 已通过学生认证（校园版）的
     */
    private Boolean verifiedOnly;

    /**
     * 按名单发时的手机号，换行、逗号或空格分隔
     */
    @Size(max = 60000, message = "名单太长，请分批发放")
    private String phones;

    /**
     * 记入版本（券补报表按它统计）；按版本发时就是该版本
     */
    @Pattern(regexp = "^$|^(park|edu|ai)$", message = "记入版本不正确")
    private String edition;

    /**
     * 发放说明（写进每张券的备注）
     */
    @Size(max = 200, message = "发放说明不能超过{max}个字符")
    private String remark;

}
