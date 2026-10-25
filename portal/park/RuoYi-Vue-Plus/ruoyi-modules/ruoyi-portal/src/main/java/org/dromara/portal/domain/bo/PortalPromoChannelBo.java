package org.dromara.portal.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.portal.domain.PortalPromoChannel;

import java.io.Serial;
import java.io.Serializable;

/**
 * 推广渠道业务对象 portal_promo_channel
 */
@Data
@AutoMapper(target = PortalPromoChannel.class, reverseConvertGenerate = false)
public class PortalPromoChannelBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "渠道ID不能为空", groups = {EditGroup.class})
    private Long channelId;

    /**
     * 渠道编码：出现在推广链接里（?ref=编码），只用字母、数字、短横线和下划线
     */
    @NotBlank(message = "渠道编码不能为空", groups = {AddGroup.class, EditGroup.class})
    @Pattern(regexp = "^[A-Za-z0-9_-]{2,32}$", message = "渠道编码只能是 2-32 位字母、数字、短横线或下划线",
        groups = {AddGroup.class, EditGroup.class})
    private String code;

    @NotBlank(message = "渠道名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 100, message = "渠道名称不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String name;

    @Size(max = 50, message = "推广人不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String owner;

    @Size(max = 50, message = "联系方式不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String contact;

    /**
     * 状态（0正常 1停用）
     */
    private String status;

    @Size(max = 500, message = "备注不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String remark;

}
