package org.dromara.portal.runner;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.portal.platform.PlatformClient;
import org.dromara.portal.service.IPortalVoucherService;
import org.dromara.portal.service.impl.PortalWalletService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 钱包定时任务（只在公共 AI 平台跑，园区版、校园版门户不管券）：
 * <ul>
 *   <li>每小时第 5 分钟（portal.voucher.hourly-cron）给持有模型券的人记一次账，再作废已到期的券
 *       （模型券回收 min(券剩余, 余额)，计入券补报表的「作废」）。ai-ops「券记录 → 到期处理」可随时手动执行；</li>
 *   <li>同一轮里接着提醒 7 天内到期的券（每张只提醒一次，站内消息），再重试没发出去的通知短信（见 PortalWalletService.runHourly）；</li>
 *   <li>启动后续发服务重启前没发完的批量发券。</li>
 * </ul>
 * 这是平台后端里的 Spring 定时任务，不是服务器上的 cron。
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class PortalVoucherJob implements ApplicationRunner {

    private final PlatformClient platform;
    private final PortalWalletService walletService;
    private final IPortalVoucherService voucherService;

    @Scheduled(cron = "${portal.voucher.hourly-cron:0 5 * * * ?}")
    public void hourly() {
        if (platform.isRemote()) {
            return;
        }
        try {
            Map<String, Integer> result = walletService.runHourly();
            if (result.values().stream().anyMatch(n -> n > 0)) {
                log.info("钱包记账与到期作废：{}", result);
            }
        } catch (Exception e) {
            log.warn("钱包记账与到期作废失败，下一轮重试：{}", e.getMessage());
        }
    }

    @Override
    public void run(ApplicationArguments args) {
        if (platform.isRemote()) {
            return;
        }
        Thread worker = new Thread(() -> {
            try {
                // 等 Token 超市一起启动完
                TimeUnit.SECONDS.sleep(30);
                voucherService.resumeBatches();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                log.warn("续发批量发券失败：{}", e.getMessage());
            }
        }, "portal-voucher-resume");
        worker.setDaemon(true);
        worker.start();
    }

}
