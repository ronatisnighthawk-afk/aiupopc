package org.dromara.portal.runner;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.portal.platform.PlatformClient;
import org.dromara.portal.platform.PortalApplySync;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 园区版、校园版门户启动后（只跑一次，不是定时任务）：
 * 补推还没推到公共 AI 平台的入驻申请 / 学生认证摘要（第一次部署时就是把已有的申请推过去），
 * 再把本门户的统一认证关联推给平台（平台据此知道谁进入过这个门户，按版本批量发券用）。
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class PortalApplySyncRunner implements ApplicationRunner {

    private final PlatformClient platform;
    private final PortalApplySync applySync;

    @Override
    public void run(ApplicationArguments args) {
        if (!platform.isRemote()) {
            return;
        }
        Thread worker = new Thread(() -> {
            try {
                // 等平台一起启动完
                TimeUnit.SECONDS.sleep(30);
                int applies = applySync.flush(500);
                int members = applySync.pushMembers();
                log.info("启动后同步到 AI 平台：申请摘要 {} 份，统一认证关联 {} 个", applies, members);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                log.warn("启动后同步到 AI 平台失败，下一次推送时再补：{}", e.getMessage());
            }
        }, "portal-apply-sync");
        worker.setDaemon(true);
        worker.start();
    }

}
