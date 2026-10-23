package org.dromara.portal.runner;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.portal.domain.PortalModel;
import org.dromara.portal.mapper.PortalModelMapper;
import org.dromara.portal.service.IPortalModelService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 新部署时模型广场为空：启动后在后台从 Token 平台（new-api）同步一次模型。
 * 同步失败不影响启动，可在后台「模型广场 → 同步 new-api」手动重试。
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class PortalModelSyncRunner implements ApplicationRunner {

    /**
     * 等 Token 平台一起启动完再同步
     */
    private static final long DELAY_SECONDS = 20;

    private final PortalModelMapper modelMapper;
    private final IPortalModelService modelService;

    @Override
    public void run(ApplicationArguments args) {
        Thread worker = new Thread(() -> {
            try {
                TimeUnit.SECONDS.sleep(DELAY_SECONDS);
                if (modelMapper.selectCount(new LambdaQueryWrapper<PortalModel>()) > 0) {
                    return;
                }
                log.info("模型广场为空，从 Token 平台同步：{}", modelService.syncFromNewApi());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                log.warn("首次同步模型失败，可在后台模型广场手动同步：{}", e.getMessage());
            }
        }, "portal-model-sync");
        worker.setDaemon(true);
        worker.start();
    }

}
