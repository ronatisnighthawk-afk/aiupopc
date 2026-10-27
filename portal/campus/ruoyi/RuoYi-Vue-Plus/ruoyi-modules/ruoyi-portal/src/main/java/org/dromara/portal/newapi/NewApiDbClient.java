package org.dromara.portal.newapi;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;

/**
 * 直连 Token 超市（new-api）的 Postgres，只做一件事：把平台用户绑定到他的 aip 账号上（users.oidc_id）。
 * <p>
 * Token 超市的「用 AIupOPC 账号登录」走 new-api 自带的 OIDC 登录：new-api 按 users.oidc_id 找人，找不到且注册关闭时直接报错，
 * 不会自己建号。new-api 没有写 oidc_id 的管理接口，所以由平台在签发授权码之前写进去：每个平台用户只绑定自己那个 aip 账号，
 * 已绑定的不覆盖，同一个 oidc_id 不会出现在两个在用的账号上。
 * <p>
 * 只有公共 AI 平台配置 portal.newapi.db-url（platform-server 加入 new-api 的 newapi_default 网络，postgres:5432 可解析）；
 * 园区版、校园版不配，{@link #enabled()} 为 false。
 */
@Slf4j
@Component
public class NewApiDbClient {

    private static final int TIMEOUT_SECONDS = 5;

    private final String url;
    private final String user;
    private final String password;

    public NewApiDbClient(@Value("${portal.newapi.db-url:}") String url,
                          @Value("${portal.newapi.db-user:}") String user,
                          @Value("${portal.newapi.db-password:}") String password) {
        this.url = StringUtils.trimToEmpty(url);
        this.user = StringUtils.trimToEmpty(user);
        this.password = Objects.toString(password, "");
        if (enabled()) {
            try {
                // Spring Boot 打包后 DriverManager 不一定自动发现驱动，显式加载一次
                Class.forName("org.postgresql.Driver");
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("配置了 portal.newapi.db-url，但缺少 Postgres 驱动", e);
            }
        }
    }

    public boolean enabled() {
        return StringUtils.isNotBlank(url);
    }

    /**
     * 把 oidcId（平台用户ID）绑定到 new-api 用户 newapiUserId 上；已经是这个值时什么也不做
     *
     * @throws ServiceException 账号不存在、已绑定了别的平台用户，或者这个平台用户已绑在别的账号上
     */
    public void bindOidc(long newapiUserId, String oidcId) {
        if (!enabled()) {
            throw new ServiceException("Token 超市一键登录未开启，请联系平台运营");
        }
        DriverManager.setLoginTimeout(TIMEOUT_SECONDS);
        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            try (PreparedStatement ps = conn.prepareStatement(
                "select id from users where oidc_id = ? and id <> ? and deleted_at is null limit 1")) {
                ps.setQueryTimeout(TIMEOUT_SECONDS);
                ps.setString(1, oidcId);
                ps.setLong(2, newapiUserId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        log.error("平台用户 {} 已绑定在 Token 超市账号 {} 上，不能再绑定账号 {}", oidcId, rs.getLong(1), newapiUserId);
                        throw new ServiceException("你的 Token 超市账号绑定有冲突，请联系平台运营");
                    }
                }
            }
            int updated;
            try (PreparedStatement ps = conn.prepareStatement(
                "update users set oidc_id = ? where id = ? and deleted_at is null and (oidc_id is null or oidc_id = '')")) {
                ps.setQueryTimeout(TIMEOUT_SECONDS);
                ps.setString(1, oidcId);
                ps.setLong(2, newapiUserId);
                updated = ps.executeUpdate();
            }
            if (updated > 0) {
                log.info("已把平台用户 {} 绑定到 Token 超市账号 {}", oidcId, newapiUserId);
                return;
            }
            try (PreparedStatement ps = conn.prepareStatement("select oidc_id from users where id = ? and deleted_at is null")) {
                ps.setQueryTimeout(TIMEOUT_SECONDS);
                ps.setLong(1, newapiUserId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new ServiceException("Token 超市账号不存在，请联系平台运营");
                    }
                    if (!oidcId.equals(rs.getString(1))) {
                        log.error("Token 超市账号 {} 已绑定了别的平台用户（{}），拒绝绑定 {}", newapiUserId, rs.getString(1), oidcId);
                        throw new ServiceException("你的 Token 超市账号绑定有冲突，请联系平台运营");
                    }
                }
            }
        } catch (SQLException e) {
            log.error("连接 Token 超市数据库失败：{}", e.getMessage());
            throw new ServiceException("Token 超市暂时无法访问，请稍后再试");
        }
    }

}
