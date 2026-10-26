package org.dromara.portal.platform;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.portal.domain.PortalAccountLink;
import org.dromara.portal.mapper.PortalAccountLinkMapper;
import org.dromara.portal.service.impl.PortalCentralAuthService;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 门户把入驻申请、学生认证的摘要推给公共 AI 平台（申请中心统一看，审核通过时平台按规则自动发券）。
 * <p>
 * 提交、审核、撤回时各推一次；平台暂时不可用时不影响门户本身的操作，记为「未推送」，
 * 等下一次推送成功后、以及门户启动时补推（{@link org.dromara.portal.runner.PortalApplySyncRunner}）。
 * 平台自己（没配 portal.platform.base-url）不推。
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class PortalApplySync {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };
    private static final int MEMBER_CHUNK = 500;

    private final PlatformClient platform;
    private final PortalCentralAuthService centralAuth;
    private final List<ApplySummarySource> sources;
    private final PortalAccountLinkMapper linkMapper;

    /**
     * 推一份申请的摘要，返回给运营看的说明：平台的发券说明，或「稍后补推」的提示；平台自己返回 null
     */
    public String push(String kind, Long applyId) {
        if (!platform.isRemote()) {
            return null;
        }
        ApplySummarySource source = source(kind);
        Result result = send(source, applyId);
        if (!result.ok()) {
            return "申请中心暂时没同步上，稍后自动补推";
        }
        flush(20);
        return result.note();
    }

    /**
     * 补推还没推成功的（每类最多 limit 份；遇到失败就停，等下一轮）
     */
    public int flush(int limit) {
        if (!platform.isRemote()) {
            return 0;
        }
        int n = 0;
        for (ApplySummarySource source : sources) {
            for (Long applyId : source.pending(limit)) {
                if (!send(source, applyId).ok()) {
                    return n;
                }
                n++;
            }
        }
        return n;
    }

    /**
     * 把本门户的统一认证关联推给平台（平台据此知道谁进入过这个门户，按版本批量发券用）
     */
    public int pushMembers() {
        if (!platform.isRemote() || !centralAuth.enabled()) {
            return 0;
        }
        List<PortalAccountLink> links = linkMapper.selectList(new LambdaQueryWrapper<PortalAccountLink>()
            .select(PortalAccountLink::getUserId, PortalAccountLink::getPlatformUserId));
        int n = 0;
        for (int i = 0; i < links.size(); i += MEMBER_CHUNK) {
            List<Map<String, Object>> chunk = new ArrayList<>();
            for (PortalAccountLink link : links.subList(i, Math.min(links.size(), i + MEMBER_CHUNK))) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("platformUserId", link.getPlatformUserId());
                row.put("extUserId", link.getUserId());
                chunk.add(row);
            }
            Integer done = platform.post("/portal/internal/site/members", null, chunk, new TypeReference<Integer>() {
            });
            n += done == null ? 0 : done;
        }
        return n;
    }

    private record Result(boolean ok, String note) {
    }

    private Result send(ApplySummarySource source, Long applyId) {
        Map<String, Object> summary = source.summaryOf(applyId);
        if (summary == null) {
            return new Result(true, null);
        }
        Map<String, Object> body = new LinkedHashMap<>(summary);
        body.put("kind", source.kind());
        Object extUserId = summary.get("extUserId");
        body.put("platformUserId", extUserId instanceof Long id ? centralAuth.platformUserIdOf(id) : null);
        try {
            Map<String, Object> resp = platform.post("/portal/internal/apply/sync", null, body, MAP_TYPE);
            String note = resp == null ? null : (String) resp.get("note");
            boolean retry = resp != null && Boolean.TRUE.equals(resp.get("retry"));
            source.synced(applyId, note, !retry);
            return new Result(true, note);
        } catch (Exception e) {
            log.warn("{} {} 的摘要没推到平台，稍后补推：{}", source.kind(), applyId, e.getMessage());
            return new Result(false, null);
        }
    }

    private ApplySummarySource source(String kind) {
        return sources.stream().filter(s -> Objects.equals(s.kind(), kind)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("没有这类申请：" + kind));
    }

}
