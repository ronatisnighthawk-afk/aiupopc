package org.dromara.portal.platform;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;

/**
 * 公共 AI 平台（ai.aiupopc.cn）内部接口客户端。
 * <p>
 * AI 办公的产品目录、咨询线索、推广渠道和兑换码都由平台统一管理：园区版、校园版门户的产品浏览由门户 nginx 直接转到平台，
 * 需要登录的咨询和兑换由门户后端经这里转给平台（{@code /portal/internal/**}，只在服务器内网可达）。
 * 配了 portal.platform.base-url 时 {@link #isRemote()} 为 true；平台自己不配，在本地处理。
 */
@Slf4j
@Component
public class PlatformClient {

    public static final String CLIENT_HEADER = "X-Platform-Client";
    public static final String SECRET_HEADER = "X-Platform-Secret";

    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE = new ParameterizedTypeReference<>() {
    };

    private final String client;
    private final String secret;
    private final RestClient restClient;
    private final JsonMapper jsonMapper;

    public PlatformClient(@Value("${portal.platform.base-url:}") String baseUrl,
                          @Value("${portal.platform.client:}") String client,
                          @Value("${portal.platform.secret:}") String secret,
                          JsonMapper jsonMapper) {
        this.client = StringUtils.trimToEmpty(client);
        this.secret = StringUtils.trimToEmpty(secret);
        this.jsonMapper = jsonMapper;
        if (StringUtils.isBlank(baseUrl)) {
            this.restClient = null;
            return;
        }
        if (StringUtils.isAnyBlank(this.client, this.secret)) {
            throw new IllegalStateException("配置了 portal.platform.base-url，但缺少 portal.platform.client 或 portal.platform.secret");
        }
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.restClient = RestClient.builder()
            .baseUrl(StringUtils.removeEnd(baseUrl, "/"))
            .requestFactory(factory)
            .build();
    }

    /**
     * 是否交给公共 AI 平台处理（门户版本为 true，平台自己为 false）
     */
    public boolean isRemote() {
        return restClient != null;
    }

    /**
     * 本版本在平台上的调用方名称（park / edu）
     */
    public String client() {
        return client;
    }

    /**
     * GET 平台内部接口，把响应里的 data 转成指定类型
     */
    public <T> T get(String path, Map<String, ?> query, TypeReference<T> type) {
        return convert(call(restClient.get().uri(b -> withQuery(b.path(path), query))), type);
    }

    /**
     * POST 平台内部接口（JSON），把响应里的 data 转成指定类型
     */
    public <T> T post(String path, Map<String, ?> query, Object body, TypeReference<T> type) {
        return convert(call(restClient.post().uri(b -> withQuery(b.path(path), query))
            .contentType(MediaType.APPLICATION_JSON).body(body)), type);
    }

    private static URI withQuery(UriBuilder builder, Map<String, ?> query) {
        if (query != null) {
            query.forEach((key, value) -> {
                if (value != null) {
                    builder.queryParam(key, value);
                }
            });
        }
        return builder.build();
    }

    private Object call(RestClient.RequestHeadersSpec<?> spec) {
        Map<String, Object> resp;
        try {
            resp = spec.header(CLIENT_HEADER, client).header(SECRET_HEADER, secret).retrieve().body(MAP_TYPE);
        } catch (Exception e) {
            log.error("调用公共 AI 平台失败：{}", e.getMessage());
            throw new ServiceException("AI 平台暂时无法访问，请稍后再试");
        }
        if (resp == null) {
            throw new ServiceException("AI 平台暂时无法访问，请稍后再试");
        }
        String code = Objects.toString(resp.get("code"), "");
        if ("401".equals(code) || "403".equals(code)) {
            // 调用方密钥不对：是部署配置问题，不把细节给用户
            log.error("公共 AI 平台拒绝了本版本（{}）的调用：{}", client, resp.get("msg"));
            throw new ServiceException("AI 平台暂时无法访问，请联系平台运营");
        }
        if (!"200".equals(code)) {
            // 平台的业务提示（如兑换码已使用）原样给用户
            throw new ServiceException(Objects.toString(resp.get("msg"), "AI 平台处理失败，请稍后再试"));
        }
        return resp.get("data");
    }

    private <T> T convert(Object data, TypeReference<T> type) {
        return type == null || data == null ? null : jsonMapper.convertValue(data, type);
    }

}
