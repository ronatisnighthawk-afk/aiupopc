package org.dromara.portal.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.portal.domain.PortalOfficeProduct;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI 办公产品业务对象 portal_office_product
 */
@Data
@AutoMapper(target = PortalOfficeProduct.class, reverseConvertGenerate = false)
public class PortalOfficeProductBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 链接只允许 http(s)，防止跳转到 javascript: 之类的地址
     */
    private static final String URL_PATTERN = "^$|^https?://\\S+$";

    @NotNull(message = "产品ID不能为空", groups = {EditGroup.class})
    private Long productId;

    @NotBlank(message = "产品名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 100, message = "产品名称不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String name;

    @Size(max = 50, message = "厂商不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String vendor;

    /**
     * 分类（1综合办公 2编程开发 3电商运营 4内容创作 5行业应用）
     */
    private String category;

    @Size(max = 200, message = "一句话介绍不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String slogan;

    @Size(max = 2000, message = "产品介绍不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String description;

    @Size(max = 2000, message = "核心能力不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String highlights;

    @Size(max = 2000, message = "典型场景不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String scenarios;

    @Size(max = 500, message = "适合谁用不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String audience;

    @Size(max = 500, message = "价格说明不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String priceNote;

    /**
     * 是否可申请试用（Y是 N否）
     */
    private String trialEnabled;

    @Size(max = 500, message = "官网地址不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    @Pattern(regexp = URL_PATTERN, message = "官网地址要以 http:// 或 https:// 开头", groups = {AddGroup.class, EditGroup.class})
    private String officialUrl;

    @Size(max = 500, message = "渠道推广链接不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    @Pattern(regexp = URL_PATTERN, message = "渠道推广链接要以 http:// 或 https:// 开头", groups = {AddGroup.class, EditGroup.class})
    private String promoUrl;

    private String tags;

    private String isRecommend;

    private Integer sort;

    /**
     * 状态（0上架 1下架）
     */
    private String status;

    private String remark;

}
