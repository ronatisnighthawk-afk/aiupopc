package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.portal.domain.PortalMember;

import java.io.Serial;
import java.io.Serializable;

/**
 * 成员主页视图对象
 * <p>
 * 公开主页不含登录账号；学校名称只在成员已认证且自己选择公开时返回。
 */
@Data
@AutoMapper(target = PortalMember.class)
public class PortalMemberVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long userId;

    private String displayName;

    private String bio;

    private String skills;

    private String track;

    private String homepageUrl;

    private String showSchool;

    private String status;

    /**
     * 是否已通过学生认证
     */
    private Boolean verified;

    /**
     * 学校名称（已认证且选择公开时才有值）
     */
    private String school;

    /**
     * 公开作品数
     */
    private Long workCount;

}
