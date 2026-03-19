package com.audio.summary.controller;

import com.audio.summary.entity.AudioTask;
import com.audio.summary.service.AudioTaskService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AudioController {

    private final AudioTaskService audioTaskService;

    public AudioController(AudioTaskService audioTaskService) {
        this.audioTaskService = audioTaskService;
    }

    /**
     * 获取所有任务列表
     */
    @GetMapping("/tasks")
    public ResponseEntity<List<AudioTask>> getAllTasks() {
        return ResponseEntity.ok(audioTaskService.getAllTasks());
    }

    /**
     * 获取单个任务详情
     */
    @GetMapping("/tasks/{id}")
    public ResponseEntity<AudioTask> getTask(@PathVariable Integer id) {
        return audioTaskService.getTaskById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    /**
     * 讯飞回调接口
     */
    @PostMapping("/callback/xf")
    public ResponseEntity<String> handleXfCallback(@RequestBody Map<String, Object> callbackData) {
        try {
            audioTaskService.handleXfCallback(callbackData);
            return ResponseEntity.ok("{\"code\":0,\"msg\":\"success\"}");
        } catch (Exception e) {
            return ResponseEntity.ok("{\"code\":1,\"msg\":\"" + e.getMessage() + "\"}");
        }
    }

    /**
     * 手动触发转写
     */
    @PostMapping("/tasks/{id}/transcribe")
    public ResponseEntity<String> transcribe(@PathVariable Integer id) {
        return audioTaskService.getTaskById(id)
            .map(task -> {
                try {
                    audioTaskService.submitTranscription(task);
                    return ResponseEntity.ok("提交成功");
                } catch (Exception e) {
                    return ResponseEntity.internalServerError().body(e.getMessage());
                }
            })
            .orElse(ResponseEntity.notFound().build());
    }

    /**
     * 手动触发Dify总结
     */
    @PostMapping("/tasks/{id}/summarize")
    public ResponseEntity<String> summarize(@PathVariable Integer id) {
        return audioTaskService.getTaskById(id)
            .map(task -> {
                audioTaskService.triggerDifySummary(task);
                return ResponseEntity.ok("提交成功");
            })
            .orElse(ResponseEntity.notFound().build());
    }
}
