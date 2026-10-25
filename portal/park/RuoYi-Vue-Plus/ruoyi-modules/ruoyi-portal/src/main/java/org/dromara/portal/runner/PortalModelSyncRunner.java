package org.dromara.portal.runner;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.portal.service.IPortalModelService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 启动后在后台从 Token 平台（new-api）同步一次模型广场，部署完不用等整点的定时同步（{@link PortalModelSyncJob}）。
 * 同步失败不影响启动，下一轮定时同步会重试，也可在后台「模型广场 → 同步 new-api」手动触发。
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class PortalModelSyncRunner implements ApplicationRunner {

    /**
     * 等 Token 平台一起启动完再同步
     */
    private static final long DELAY_SECONDS = 20;

    private final IPortalModelService modelService;

    @Override
    public void run(ApplicationArguments args) {
        Thread worker = new Thread(() -> {
            try {
                TimeUnit.SECONDS.sleep(DELAY_SECONDS);
                log.info("启动后同步模型广场：{}", modelService.syncFromNewApi());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                log.warn("启动后同步模型失败，下一轮定时同步会重试：{}", e.getMessage());
            }
        }, "portal-model-sync");
        worker.setDaemon(true);
        worker.start();
    }

}
