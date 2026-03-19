package com.audio.summary.config;

import com.audio.summary.service.AudioTaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.List;

@Configuration
public class ScanTask {
    private static final Logger log = LoggerFactory.getLogger(ScanTask.class);

    private final AudioTaskService audioTaskService;

    public ScanTask(AudioTaskService audioTaskService) {
        this.audioTaskService = audioTaskService;
    }

    /**
     * 每10秒扫描一次目录
     */
    @Scheduled(fixedDelayString = "${scan.interval:10000}")
    public void scanDirectory() {
        try {
            // 扫描新文件
            audioTaskService.scanAndCreateTasks();
            
            // 处理待转写的任务
            List<com.audio.summary.entity.AudioTask> pendingTasks = audioTaskService.getPendingTasks();
            for (com.audio.summary.entity.AudioTask task : pendingTasks) {
                try {
                    audioTaskService.submitTranscription(task);
                } catch (Exception e) {
                    log.error("提交转写任务失败: {}", task.getFileName(), e);
                }
            }
        } catch (Exception e) {
            log.error("扫描任务异常", e);
        }
    }
}
