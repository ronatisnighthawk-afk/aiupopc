package org.dromara.portal.platform;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * AIGC 创作平台内部接口客户端（公共 AI 平台「我的 → 我的作品」用）：服务器之间直连 aigc-studio，
 * 用本平台的单点登录密钥（portal.sso.secret，AIGC 那边是 AI_SSO_SECRET）认证。没配地址时 {@link #isConfigured()} 为 false。
 */
@Slf4j
@Component
public class AigcClient {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE = new ParameterizedTypeReference<>() {
    };

    private final String secret;
    private final String publicUrl;
    private final RestClient restClient;

    public AigcClient(@Value("${portal.aigc.internal-url:}") String internalUrl,
                      @Value("${portal.aigc.public-url:}") String publicUrl,
                      @Value("${portal.sso.secret:}") String secret) {
        this.secret = StringUtils.trimToEmpty(secret);
        this.publicUrl = StringUtils.removeEnd(StringUtils.trimToEmpty(publicUrl), "/");
        if (StringUtils.isBlank(internalUrl) || StringUtils.isBlank(this.secret)) {
            this.restClient = null;
            return;
        }
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(15));
        this.restClient = RestClient.builder()
            .baseUrl(StringUtils.removeEnd(internalUrl.trim(), "/"))
            .requestFactory(factory)
            .build();
    }

    public boolean isConfigured() {
        return restClient != null;
    }

    /**
     * AIGC 的公网地址（作品文件、作品页链接拼在它后面）
     */
    public String publicUrl() {
        return publicUrl;
    }

    /**
     * 某个平台用户在 AIGC 的作品（最近的在前）：状态、封面、视频、发布与展厅同步状态
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> works(Long platformUserId, int limit) {
        if (!isConfigured()) {
            throw new ServiceException("AIGC 创作平台暂未接通");
        }
        Map<String, Object> resp;
        try {
            resp = restClient.get()
                .uri(b -> b.path("/api/internal/works").queryParam("uid", "u:" + platformUserId).queryParam("limit", limit).build())
                .header("X-Sso-Secret", secret)
                .retrieve()
                .body(MAP_TYPE);
        } catch (Exception e) {
            log.warn("查询 AIGC 作品失败：{}", e.getMessage());
            throw new ServiceException("AIGC 创作平台暂时无法访问，请稍后再试");
        }
        Object jobs = resp == null ? null : resp.get("jobs");
        return jobs instanceof List<?> list ? (List<Map<String, Object>>) list : List.of();
    }

}
