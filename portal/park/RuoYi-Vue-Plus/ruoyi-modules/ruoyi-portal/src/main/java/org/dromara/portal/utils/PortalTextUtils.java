package org.dromara.portal.utils;

import org.dromara.common.core.utils.StringUtils;
import org.springframework.web.util.HtmlUtils;

import java.util.Arrays;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 门户用户输入的文本处理：纯文本转安全 HTML、链接校验
 */
public final class PortalTextUtils {

    private static final Pattern HTTP_URL = Pattern.compile("^https?://[^\\s<>\"']+$", Pattern.CASE_INSENSITIVE);

    private PortalTextUtils() {
    }

    /**
     * 门户用户填的纯文本：先转义，再按空行分段、按换行加 br。空内容返回 null
     */
    public static String toSafeHtml(String text) {
        if (StringUtils.isBlank(text)) {
            return null;
        }
        String escaped = HtmlUtils.htmlEscape(text.strip());
        return Arrays.stream(escaped.split("\\R\\s*\\R"))
            .map(String::strip)
            .filter(StringUtils::isNotBlank)
            .map(p -> "<p>" + p.replaceAll("\\R", "<br>") + "</p>")
            .collect(Collectors.joining());
    }

    /**
     * 只接受 http / https 链接，防止 javascript: 之类的链接出现在公开页面
     */
    public static boolean isHttpUrl(String url) {
        return StringUtils.isNotBlank(url) && HTTP_URL.matcher(url.strip()).matches();
    }

    /**
     * 空串统一成 null，其余去掉首尾空白
     */
    public static String trimToNull(String text) {
        return StringUtils.isBlank(text) ? null : text.strip();
    }

}
