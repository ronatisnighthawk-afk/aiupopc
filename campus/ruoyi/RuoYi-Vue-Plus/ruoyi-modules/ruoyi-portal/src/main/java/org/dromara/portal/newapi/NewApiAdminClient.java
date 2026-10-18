package org.dromara.portal.newapi;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Token 平台（new-api）管理接口客户端。
 * <p>
 * 管理员接口用系统访问令牌（portal.newapi.admin-token，请求头 New-Api-User 为管理员 ID）；
 * 给门户用户建令牌时，先以该用户身份登录拿到访问令牌，再调用用户自己的令牌接口。
 * 未配置管理令牌时 {@link #isConfigured()} 为 false，调用方应降级处理。
 */
@Slf4j
@Component
public class NewApiAdminClient {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE = new ParameterizedTypeReference<>() {
    };

    private final String adminToken;
    private final Long adminUserId;
    private final RestClient restClient;

    public NewApiAdminClient(@Value("${portal.newapi.base-url:http://host.docker.internal:3000}") String baseUrl,
                             @Value("${portal.newapi.admin-token:}") String adminToken,
                             @Value("${portal.newapi.admin-user-id:1}") Long adminUserId) {
        this.adminToken = StringUtils.trimToEmpty(adminToken);
        this.adminUserId = adminUserId;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(20));
        this.restClient = RestClient.builder()
            .baseUrl(StringUtils.removeEnd(baseUrl, "/"))
            .requestFactory(factory)
            .build();
    }

    public boolean isConfigured() {
        return StringUtils.isNotBlank(adminToken);
    }

    // ------------------------------------------------------------------ 通用调用

    /**
     * 以管理员身份调用，返回响应中的 data
     */
    public Object get(String pathAndQuery) {
        return call(HttpMethod.GET, pathAndQuery, null, adminHeaders());
    }

    private Map<String, String> adminHeaders() {
        if (!isConfigured()) {
            throw new ServiceException("未配置 Token 平台管理令牌");
        }
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken);
        headers.put("New-Api-User", String.valueOf(adminUserId));
        return headers;
    }

    private static Map<String, String> userHeaders(long userId, String accessToken) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
        headers.put("New-Api-User", String.valueOf(userId));
        return headers;
    }

    private Object call(HttpMethod method, String pathAndQuery, Object body, Map<String, String> headers) {
        Map<String, Object> resp;
        try {
            RestClient.RequestBodySpec spec = restClient.method(method).uri(pathAndQuery);
            if (headers != null) {
                headers.forEach((name, value) -> spec.header(name, value));
            }
            if (body != null) {
                spec.contentType(MediaType.APPLICATION_JSON).body(body);
            }
            resp = spec.retrieve().body(MAP_TYPE);
        } catch (RestClientResponseException e) {
            throw new ServiceException("Token 平台请求失败（HTTP " + e.getStatusCode().value() + "）");
        } catch (Exception e) {
            throw new ServiceException("Token 平台暂时无法访问：" + e.getMessage());
        }
        if (resp == null || !Boolean.TRUE.equals(resp.get("success"))) {
            throw new ServiceException("Token 平台返回失败：" + (resp == null ? "无响应" : resp.get("message")));
        }
        return resp.get("data");
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> items(Object data) {
        Object list = data instanceof Map<?, ?> map ? (map.get("items") != null ? map.get("items") : map.get("data")) : data;
        List<Map<String, Object>> rows = new ArrayList<>();
        if (list instanceof List<?> values) {
            for (Object value : values) {
                if (value instanceof Map<?, ?> row) {
                    rows.add((Map<String, Object>) row);
                }
            }
        }
        return rows;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object data) {
        return data instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------------ 统计

    /**
     * 用量数据看板：按小时、用户、模型汇总的调用次数、Token 数与额度消耗
     */
    public List<Map<String, Object>> quotaData(long startTimestamp, long endTimestamp) {
        return items(get("/api/data/?start_timestamp=" + startTimestamp + "&end_timestamp=" + endTimestamp));
    }

    /**
     * 某个用户的消费记录（type=2），按时间倒序
     */
    public List<Map<String, Object>> consumeLogs(String username, int page, int size) {
        return items(get("/api/log/?type=2&p=" + page + "&page_size=" + size + "&username=" + encode(username)));
    }

    // ------------------------------------------------------------------ 用户与额度

    public void createUser(String username, String password, String displayName) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", username);
        body.put("password", password);
        body.put("display_name", displayName);
        call(HttpMethod.POST, "/api/user/", body, adminHeaders());
    }

    /**
     * 按用户名精确查找，返回用户 ID；不存在返回 null
     */
    public Long findUserId(String username) {
        for (Map<String, Object> row : items(get("/api/user/search?p=1&page_size=100&keyword=" + encode(username)))) {
            if (Objects.equals(username, row.get("username")) && row.get("id") instanceof Number id) {
                return id.longValue();
            }
        }
        return null;
    }

    public Map<String, Object> getUser(long userId) {
        return asMap(get("/api/user/" + userId));
    }

    /**
     * 管理员重设用户密码（账号已存在但本地没有记录时用）
     */
    public void resetPassword(long userId, String password) {
        Map<String, Object> user = new LinkedHashMap<>(getUser(userId));
        user.put("id", userId);
        user.put("password", password);
        call(HttpMethod.PUT, "/api/user/", user, adminHeaders());
    }

    /**
     * 给用户增加额度（额度单位：500000 = 1 美元）
     */
    public void addQuota(long userId, long quota) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", userId);
        body.put("action", "add_quota");
        body.put("mode", quota >= 0 ? "add" : "subtract");
        body.put("value", Math.abs(quota));
        call(HttpMethod.POST, "/api/user/manage", body, adminHeaders());
    }

    // ------------------------------------------------------------------ 以用户身份建令牌

    /**
     * 以用户身份登录，返回访问令牌
     */
    public String login(String username, String password) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", username);
        body.put("password", password);
        Map<String, Object> bundle = asMap(call(HttpMethod.POST, "/api/user/login", body, null));
        String token = Objects.toString(bundle.get("access_token"), "");
        if (StringUtils.isBlank(token)) {
            throw new ServiceException("Token 平台登录未返回访问令牌");
        }
        return token;
    }

    /**
     * 为用户新建一个不限额的令牌（实际可用额度受用户余额限制），返回完整 key（sk- 开头）
     */
    public String createTokenKey(long userId, String accessToken, String tokenName) {
        Map<String, String> headers = userHeaders(userId, accessToken);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", tokenName);
        body.put("remain_quota", 0);
        body.put("unlimited_quota", true);
        body.put("expired_time", -1);
        call(HttpMethod.POST, "/api/token/", body, headers);
        Long tokenId = null;
        for (Map<String, Object> row : items(call(HttpMethod.GET, "/api/token/?p=1&page_size=100", null, headers))) {
            if (Objects.equals(tokenName, row.get("name")) && row.get("id") instanceof Number id) {
                if (tokenId == null || id.longValue() > tokenId) {
                    tokenId = id.longValue();
                }
            }
        }
        if (tokenId == null) {
            throw new ServiceException("Token 平台没有找到刚创建的令牌");
        }
        String key = Objects.toString(asMap(call(HttpMethod.POST, "/api/token/" + tokenId + "/key", Map.of(), headers)).get("key"), "");
        if (StringUtils.isBlank(key)) {
            throw new ServiceException("Token 平台没有返回令牌 key");
        }
        return key.startsWith("sk-") ? key : "sk-" + key;
    }

}
