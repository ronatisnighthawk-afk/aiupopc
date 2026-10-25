package org.dromara.portal.runner;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.portal.service.IPortalModelService;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * 定时从 Token 平台（new-api）同步模型广场（默认每小时第 10 分钟）：新模型自动上架，价格跟着 Token 平台走，
 * Token 平台不再提供的模型自动下架。Token 平台的定价脚本每天 04:00 跑，04:10 这一轮就会把新价格带过来。
 * 后台「模型广场 → 同步 new-api」仍可随时手动触发。
 */
@Slf4j
@RequiredArgsConstructor
@Configuration
@EnableScheduling
public class PortalModelSyncJob {

    private final IPortalModelService modelService;

    @Scheduled(cron = "${portal.model.sync-cron:0 10 * * * ?}")
    public void sync() {
        try {
            log.info("模型广场定时同步：{}", modelService.syncFromNewApi());
        } catch (Exception e) {
            log.warn("模型广场定时同步失败，下一轮重试：{}", e.getMessage());
        }
    }

}
