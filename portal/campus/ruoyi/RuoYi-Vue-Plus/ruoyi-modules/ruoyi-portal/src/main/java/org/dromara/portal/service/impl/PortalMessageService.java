package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.PortalMessage;
import org.dromara.portal.domain.PortalSmsLog;
import org.dromara.portal.domain.vo.PortalMessageVo;
import org.dromara.portal.domain.vo.PortalSmsLogVo;
import org.dromara.portal.mapper.PortalMessageMapper;
import org.dromara.portal.mapper.PortalSmsLogMapper;
import org.dromara.portal.mapper.PortalUserSiteMapper;
import org.dromara.portal.mapper.PortalVoucherMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 站内消息的查看与已读（AI 平台「我的 → 消息」），以及运营后台的消息、短信记录查询
 */
@RequiredArgsConstructor
@Service
public class PortalMessageService {

    private static final Set<String> CATEGORIES = Set.of(PortalMessage.APPLY, PortalMessage.WALLET);

    private final PortalMessageMapper messageMapper;
    private final PortalSmsLogMapper smsLogMapper;
    private final PortalVoucherMapper voucherMapper;
    private final PortalUserSiteMapper siteMapper;

    /**
     * 我的消息，新的在前
     *
     * @param category   apply 申请进度 / wallet 钱包与券，空为全部
     * @param unreadOnly 只看未读
     */
    public PageResult<PortalMessageVo> myMessages(Long userId, String category, boolean unreadOnly, PageQuery pageQuery) {
        int size = Math.min(Math.max(pageQuery.getPageSize() == null ? 10 : pageQuery.getPageSize(), 1), 50);
        int num = Math.max(pageQuery.getPageNum() == null ? 1 : pageQuery.getPageNum(), 1);
        Page<PortalMessageVo> page = messageMapper.selectVoPage(new Page<>(num, size), new LambdaQueryWrapper<PortalMessage>()
            .eq(PortalMessage::getUserId, userId)
            .eq(category != null && CATEGORIES.contains(category), PortalMessage::getCategory, category)
            .eq(unreadOnly, PortalMessage::getReadFlag, PortalMessage.UNREAD)
            .orderByDesc(PortalMessage::getCreateTime)
            .orderByDesc(PortalMessage::getMessageId));
        page.getRecords().forEach(vo -> {
            vo.setUserId(null);
            vo.setRefKey(null);
        });
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    public long unreadCount(Long userId) {
        return messageMapper.selectCount(new LambdaQueryWrapper<PortalMessage>()
            .eq(PortalMessage::getUserId, userId)
            .eq(PortalMessage::getReadFlag, PortalMessage.UNREAD));
    }

    /**
     * 标一条已读（只能标自己的），返回是否改了
     */
    public boolean markRead(Long userId, Long messageId) {
        return messageMapper.update(null, new LambdaUpdateWrapper<PortalMessage>()
            .set(PortalMessage::getReadFlag, PortalMessage.READ)
            .set(PortalMessage::getReadTime, LocalDateTime.now())
            .eq(PortalMessage::getMessageId, messageId)
            .eq(PortalMessage::getUserId, userId)
            .eq(PortalMessage::getReadFlag, PortalMessage.UNREAD)) > 0;
    }

    /**
     * 全部标为已读，返回标了几条
     */
    public int markAllRead(Long userId) {
        return messageMapper.update(null, new LambdaUpdateWrapper<PortalMessage>()
            .set(PortalMessage::getReadFlag, PortalMessage.READ)
            .set(PortalMessage::getReadTime, LocalDateTime.now())
            .eq(PortalMessage::getUserId, userId)
            .eq(PortalMessage::getReadFlag, PortalMessage.UNREAD));
    }

    /**
     * 运营后台：站内消息（按手机号、事件、已读筛选），带收件人和短信状态
     */
    public PageResult<PortalMessageVo> queryMessages(String phone, String event, String readFlag, PageQuery pageQuery) {
        List<Long> users = usersOfPhone(phone);
        Page<PortalMessageVo> page = messageMapper.selectVoPage(pageQuery.build(), new LambdaQueryWrapper<PortalMessage>()
            .in(users != null, PortalMessage::getUserId, users)
            .eq(StringUtils.isNotBlank(event), PortalMessage::getEvent, event)
            .eq(StringUtils.isNotBlank(readFlag), PortalMessage::getReadFlag, readFlag)
            .orderByDesc(PortalMessage::getCreateTime)
            .orderByDesc(PortalMessage::getMessageId));
        List<PortalMessageVo> rows = page.getRecords();
        fillUsers(rows, PortalMessageVo::getUserId, (vo, user) -> {
            vo.setUserName(user.get("userName"));
            vo.setPhone(user.get("phone"));
        });
        List<Long> ids = rows.stream().map(PortalMessageVo::getMessageId).toList();
        if (!ids.isEmpty()) {
            Map<Long, String> sms = messageMapper.selectSmsStatus(ids).stream().collect(Collectors.toMap(
                row -> Long.valueOf(String.valueOf(row.get("messageId"))), row -> String.valueOf(row.get("status")), (a, b) -> a));
            rows.forEach(vo -> vo.setSmsStatus(sms.get(vo.getMessageId())));
        }
        return PageResult.build(rows, page.getTotal());
    }

    /**
     * 运营后台：通知短信发送记录（按手机号、状态、事件筛选），带收件人和对应消息的标题
     */
    public PageResult<PortalSmsLogVo> querySms(String phone, String status, String event, PageQuery pageQuery) {
        Page<PortalSmsLogVo> page = smsLogMapper.selectVoPage(pageQuery.build(), new LambdaQueryWrapper<PortalSmsLog>()
            .eq(StringUtils.isNotBlank(phone), PortalSmsLog::getPhone, StringUtils.trimToEmpty(phone))
            .eq(StringUtils.isNotBlank(status), PortalSmsLog::getStatus, status)
            .eq(StringUtils.isNotBlank(event), PortalSmsLog::getEvent, event)
            .orderByDesc(PortalSmsLog::getCreateTime)
            .orderByDesc(PortalSmsLog::getLogId));
        List<PortalSmsLogVo> rows = page.getRecords();
        fillUsers(rows, PortalSmsLogVo::getUserId, (vo, user) -> vo.setUserName(user.get("userName")));
        List<Long> ids = rows.stream().map(PortalSmsLogVo::getMessageId).filter(id -> id != null).distinct().toList();
        if (!ids.isEmpty()) {
            Map<Long, String> titles = messageMapper.selectByIds(ids).stream()
                .collect(Collectors.toMap(PortalMessage::getMessageId, PortalMessage::getTitle, (a, b) -> a));
            rows.forEach(vo -> vo.setTitle(vo.getMessageId() == null ? "运营后台发的测试短信" : titles.get(vo.getMessageId())));
        } else {
            rows.forEach(vo -> vo.setTitle(vo.getMessageId() == null ? "运营后台发的测试短信" : null));
        }
        return PageResult.build(rows, page.getTotal());
    }

    /**
     * 手机号对应的平台用户；没填返回 null（不筛），填了但找不到返回一个不存在的 ID
     */
    private List<Long> usersOfPhone(String phone) {
        if (StringUtils.isBlank(phone)) {
            return null;
        }
        List<Long> ids = siteMapper.selectByPhones(List.of(phone.trim())).stream()
            .map(row -> Long.valueOf(String.valueOf(row.get("userId")))).toList();
        return ids.isEmpty() ? List.of(-1L) : ids;
    }

    private <T> void fillUsers(List<T> rows, Function<T, Long> idOf, BiConsumer<T, Map<String, String>> apply) {
        List<Long> ids = rows.stream().map(idOf).filter(id -> id != null).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, Map<String, String>> users = new HashMap<>();
        for (Map<String, Object> row : voucherMapper.selectUserBriefs(ids)) {
            Map<String, String> user = new HashMap<>();
            user.put("userName", row.get("userName") == null ? null : String.valueOf(row.get("userName")));
            user.put("phone", row.get("phone") == null ? null : String.valueOf(row.get("phone")));
            users.put(Long.valueOf(String.valueOf(row.get("userId"))), user);
        }
        rows.forEach(row -> {
            Map<String, String> user = users.get(idOf.apply(row));
            if (user != null) {
                apply.accept(row, user);
            }
        });
    }

}
