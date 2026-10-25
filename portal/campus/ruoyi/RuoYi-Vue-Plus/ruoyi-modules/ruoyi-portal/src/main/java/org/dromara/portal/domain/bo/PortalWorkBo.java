package org.dromara.portal.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;

import java.io.Serial;
import java.io.Serializable;

/**
 * 作品业务对象
 * <p>
 * 成员提交和修改作品时分别用 AddGroup / EditGroup 校验；后台和公开列表复用其中的筛选字段。
 */
@Data
public class PortalWorkBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 作品ID
     */
    @NotNull(message = "作品ID不能为空", groups = {EditGroup.class})
    private Long workId;

    /**
     * 作品名称
     */
    @NotBlank(message = "作品名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 60, message = "作品名称不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String title;

    /**
     * 作品类型
     */
    @NotBlank(message = "请选择作品类型", groups = {AddGroup.class, EditGroup.class})
    @Pattern(regexp = "^[1-59]$", message = "作品类型不正确", groups = {AddGroup.class, EditGroup.class})
    private String workType;

    /**
     * 赛道
     */
    @Pattern(regexp = "^$|^[1-4]$", message = "赛道不正确", groups = {AddGroup.class, EditGroup.class})
    private String track;

    /**
     * 作品链接（http 或 https）
     */
    @NotBlank(message = "作品链接不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 500, message = "链接不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String linkUrl;

    /**
     * 作品说明（纯文本）
     */
    @NotBlank(message = "作品说明不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(min = 10, max = 2000, message = "作品说明需要 {min}—{max} 个字，说说它解决了什么问题、你负责了哪部分",
        groups = {AddGroup.class, EditGroup.class})
    private String description;

    /**
     * 标签，逗号分隔
     */
    @Size(max = 120, message = "标签不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String tags;

    /**
     * 作者（筛选用）
     */
    private Long userId;

    /**
     * 审核状态（筛选用）
     */
    private String auditStatus;

}
