package org.dromara.portal;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.portal.domain.PortalApplySummary;
import org.dromara.portal.mapper.PortalApplyCenterMapper;
import org.dromara.portal.mapper.PortalApplySummaryMapper;
import org.dromara.portal.mapper.PortalUserSiteMapper;
import org.dromara.portal.service.IPortalApplyCenterService.SummaryBody;
import org.dromara.portal.service.IPortalVoucherService;
import org.dromara.portal.service.impl.PortalApplyCenterServiceImpl;
import org.dromara.portal.service.impl.PortalNotifyService;
import org.dromara.portal.service.impl.PortalVoucherServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 申请摘要同步的幂等：同一份摘要连推两次不重复写、不重复发券、不重复通知；状态变了仍然更新并可以再通知。
 * <p>
 * 工程默认只跑 dev 标签（surefire groups=profiles.active）。
 */
@Tag("dev")
class PortalApplySyncIdempotencyTest {

    private static final String NOTE = "已自动发放：入驻券 10 元，2026-12-01 到期";

    private PortalApplySummaryMapper summaryMapper;
    private PortalUserSiteMapper siteMapper;
    private IPortalVoucherService voucherService;
    private PortalNotifyService notifyService;
    private PortalApplyCenterServiceImpl service;

    @BeforeEach
    void setUp() {
        summaryMapper = mock(PortalApplySummaryMapper.class);
        siteMapper = mock(PortalUserSiteMapper.class);
        voucherService = mock(IPortalVoucherService.class);
        notifyService = mock(PortalNotifyService.class);
        service = new PortalApplyCenterServiceImpl(mock(PortalApplyCenterMapper.class), summaryMapper, siteMapper,
            voucherService, notifyService);
        when(voucherService.issueForEvent(anyString(), anyString(), any(), any())).thenReturn(NOTE);
    }

    @Test
    @DisplayName("第一次推待审核：写一行，不发券，不通知")
    void firstPendingInsertsOnce() {
        when(summaryMapper.selectByBizKey("park", "settle", 88L)).thenReturn(null);

        Map<String, Object> result = service.syncSummary("park", body("0", null, null));

        assertFalse((Boolean) result.get("duplicate"));
        assertFalse((Boolean) result.get("retry"));
        assertNull(result.get("note"));
        verify(summaryMapper).insert(any(PortalApplySummary.class));
        verify(siteMapper).touch(9L, "park", 7L);
        verify(voucherService, never()).issueForEvent(anyString(), anyString(), any(), any());
        // 待审核也会进通知入口，由 applyResult 自己丢掉（不是通过 / 驳回就不写消息）
        verify(notifyService).applyResult(any());
    }

    @Test
    @DisplayName("同一份待审核再推：不写、不刷新进入记录，返回已处理")
    void samePendingIsReplay() {
        when(summaryMapper.selectByBizKey("park", "settle", 88L)).thenReturn(rowOf(body("0", null, null), null));

        Map<String, Object> result = service.syncSummary("park", body("0", null, null));

        assertTrue((Boolean) result.get("duplicate"));
        assertNull(result.get("note"));
        verify(summaryMapper, never()).insert(any(PortalApplySummary.class));
        verify(summaryMapper, never()).updateById(any(PortalApplySummary.class));
        verify(siteMapper, never()).touch(anyLong(), anyString(), any());
        verify(notifyService, never()).applyResult(any());
    }

    @Test
    @DisplayName("审核通过再推同一份：发券说明不变，不再发券、不再通知")
    void sameApprovedKeepsNote() {
        SummaryBody approved = body("1", "2026-11-04 10:15:00", "通过");
        when(summaryMapper.selectByBizKey("park", "settle", 88L)).thenReturn(rowOf(approved, NOTE));

        Map<String, Object> result = service.syncSummary("park", approved);

        assertTrue((Boolean) result.get("duplicate"));
        assertFalse((Boolean) result.get("retry"));
        assertEquals(NOTE, result.get("note"));
        verify(voucherService, never()).issueForEvent(anyString(), anyString(), any(), any());
        verify(summaryMapper, never()).updateById(any(PortalApplySummary.class));
        verify(notifyService, never()).applyResult(any());
        verify(siteMapper, never()).touch(anyLong(), anyString(), any());
    }

    @Test
    @DisplayName("第一次审核通过：发券、通知一次")
    void firstApprovedIssuesAndNotifies() {
        when(summaryMapper.selectByBizKey("park", "settle", 88L)).thenReturn(null);

        Map<String, Object> result = service.syncSummary("park", body("1", "2026-11-04 10:15:00", "通过"));

        assertFalse((Boolean) result.get("duplicate"));
        assertFalse((Boolean) result.get("retry"));
        assertEquals(NOTE, result.get("note"));
        verify(voucherService).issueForEvent(anyString(), anyString(), any(), any());
        verify(notifyService).applyResult(any());
        verify(summaryMapper).insert(any(PortalApplySummary.class));
    }

    @Test
    @DisplayName("通过改驳回：更新摘要，再通知一次，不再发券")
    void statusChangeUpdatesAndNotifies() {
        SummaryBody approved = body("1", "2026-11-04 10:15:00", "通过");
        when(summaryMapper.selectByBizKey("park", "settle", 88L)).thenReturn(rowOf(approved, NOTE));

        Map<String, Object> result = service.syncSummary("park", body("2", "2026-11-04 11:20:00", "改判驳回"));

        assertFalse((Boolean) result.get("duplicate"));
        assertNull(result.get("note"));
        verify(summaryMapper).updateById(any(PortalApplySummary.class));
        verify(notifyService).applyResult(any());
        verify(voucherService, never()).issueForEvent(anyString(), anyString(), any(), any());
    }

    @Test
    @DisplayName("审核通过但只改了审核时间：仍更新，并可以再通知")
    void auditTimeChangeNotifiesAgain() {
        when(summaryMapper.selectByBizKey("park", "settle", 88L))
            .thenReturn(rowOf(body("1", "2026-11-04 10:15:00", "通过"), NOTE));

        Map<String, Object> result = service.syncSummary("park", body("1", "2026-11-04 11:20:00", "通过"));

        assertFalse((Boolean) result.get("duplicate"));
        verify(summaryMapper).updateById(any(PortalApplySummary.class));
        verify(notifyService).applyResult(any());
        verify(voucherService).issueForEvent(anyString(), anyString(), any(), any());
    }

    @Test
    @DisplayName("上次发券失败：同一份摘要再推会重试发券，成功后不再标成重复")
    void failedVoucherRetries() {
        SummaryBody approved = body("1", "2026-11-04 10:15:00", "通过");
        PortalApplySummary failed = rowOf(approved, "已自动发放：入驻券 " + PortalVoucherServiceImpl.RETRY_HINT + "，稍后自动重试");
        when(summaryMapper.selectByBizKey("park", "settle", 88L)).thenReturn(failed);

        Map<String, Object> result = service.syncSummary("park", approved);

        assertFalse((Boolean) result.get("duplicate"));
        assertFalse((Boolean) result.get("retry"));
        assertEquals(NOTE, result.get("note"));
        verify(voucherService).issueForEvent(anyString(), anyString(), any(), any());
        verify(summaryMapper).updateById(any(PortalApplySummary.class));
        verify(notifyService, never()).applyResult(any());
        verify(siteMapper, never()).touch(anyLong(), anyString(), any());
    }

    @Test
    @DisplayName("并发第一次推被唯一键拦住：按已写下的那行返回已处理，不再更新")
    void duplicateKeyReturnsProcessed() {
        SummaryBody pending = body("0", null, null);
        when(summaryMapper.selectByBizKey("park", "settle", 88L)).thenReturn(null, rowOf(pending, null));
        when(summaryMapper.insert(any(PortalApplySummary.class))).thenThrow(new DuplicateKeyException("uk_apply_summary"));

        Map<String, Object> result = service.syncSummary("park", pending);

        assertTrue((Boolean) result.get("duplicate"));
        verify(summaryMapper, never()).updateById(any(PortalApplySummary.class));
        verify(siteMapper, never()).touch(anyLong(), anyString(), any());
        verify(notifyService, never()).applyResult(any());
    }

    @Test
    @DisplayName("超长标题按入库时的截断比较，第二次仍算同一份")
    void truncatedTitleStillMatches() {
        String title = "项".repeat(220);
        SummaryBody incoming = new SummaryBody("settle", 88L, 7L, 9L, title, "张三", "13800000000", "0", null,
            "2026-11-04 09:00:00", null);
        PortalApplySummary stored = rowOf(body("0", null, null), null);
        stored.setTitle(title.substring(0, 200));
        when(summaryMapper.selectByBizKey("park", "settle", 88L)).thenReturn(stored);

        Map<String, Object> result = service.syncSummary("park", incoming);

        assertTrue((Boolean) result.get("duplicate"));
        verify(summaryMapper, never()).updateById(any(PortalApplySummary.class));
    }

    @Test
    @DisplayName("摘要不完整直接拒绝")
    void incompleteRejected() {
        assertThrows(ServiceException.class, () -> service.syncSummary("park", null));
        verify(summaryMapper, never()).insert(any(PortalApplySummary.class));
    }

    @Test
    @DisplayName("发券失败的标记只留在返回的 retry 上，不写进说明")
    void retryMarkStripped() {
        when(summaryMapper.selectByBizKey("edu", "student", 88L)).thenReturn(null);
        when(voucherService.issueForEvent(anyString(), anyString(), any(), any()))
            .thenReturn(PortalVoucherServiceImpl.RETRY_MARK + "已自动发放：学生券 " + PortalVoucherServiceImpl.RETRY_HINT + "，稍后自动重试");

        Map<String, Object> result = service.syncSummary("edu",
            new SummaryBody("student", 88L, 7L, 9L, "某某大学", "李四", "13800000001", "1", "通过",
                "2026-11-04 09:00:00", "2026-11-04 10:15:00"));

        assertTrue((Boolean) result.get("retry"));
        assertFalse(String.valueOf(result.get("note")).contains(PortalVoucherServiceImpl.RETRY_MARK));
        verify(notifyService, times(1)).applyResult(any());
    }

    private static SummaryBody body(String status, String auditTime, String remark) {
        return new SummaryBody("settle", 88L, 7L, 9L, "项目", "张三", "13800000000", status, remark,
            "2026-11-04 09:00:00", auditTime);
    }

    private static PortalApplySummary rowOf(SummaryBody body, String voucherNote) {
        PortalApplySummary row = new PortalApplySummary();
        row.setSummaryId(1L);
        row.setSource("park");
        row.setApplyKind(body.kind());
        row.setExtApplyId(body.extApplyId());
        row.setExtUserId(body.extUserId());
        row.setPlatformUserId(body.platformUserId());
        row.setTitle(body.title());
        row.setApplicant(body.applicant());
        row.setContactPhone(body.contactPhone());
        row.setStatus(body.status());
        row.setAuditRemark(body.auditRemark());
        row.setSubmitTime(LocalDateTime.of(2026, 11, 4, 9, 0));
        row.setAuditTime(body.auditTime() == null ? null : LocalDateTime.parse(body.auditTime().replace(' ', 'T')));
        row.setVoucherNote(voucherNote);
        return row;
    }

}
