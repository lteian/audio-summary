package com.audio.summary.service;

import com.audio.summary.entity.AudioTask;
import com.audio.summary.repository.AudioTaskRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class AudioTaskService {
    private static final Logger log = LoggerFactory.getLogger(AudioTaskService.class);

    private final AudioTaskRepository repository;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${xf.asr.url}")
    private String xfAsrUrl;

    @Value("${xf.asr.appId}")
    private String xfAppId;

    @Value("${xf.asr.apiKey}")
    private String xfApiKey;

    @Value("${xf.asr.secretKey}")
    private String xfSecretKey;

    @Value("${xf.asr.callback}")
    private String xfCallback;

    @Value("${dify.api.url}")
    private String difyApiUrl;

    @Value("${dify.api.key}")
    private String difyApiKey;

    @Value("${recording.local.path}")
    private String scanPath;

    private final Set<String> processedFiles = Collections.synchronizedSet(new HashSet<>());

    public AudioTaskService(AudioTaskRepository repository) {
        this.repository = repository;
        this.restTemplate = new RestTemplate();
    }

    /**
     * 扫描目录发现新MP3文件
     */
    public void scanAndCreateTasks() {
        File dir = new File(scanPath);
        if (!dir.exists() || !dir.isDirectory()) {
            log.warn("扫描目录不存在: {}", scanPath);
            return;
        }

        File[] files = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".mp3"));
        if (files == null) return;

        for (File file : files) {
            String path = file.getAbsolutePath();
            if (processedFiles.contains(path)) continue;

            // 检查是否已存在
            if (repository.findByFilePath(path).isPresent()) {
                processedFiles.add(path);
                continue;
            }

            // 创建新任务
            AudioTask task = new AudioTask();
            task.setFileName(file.getName());
            task.setFilePath(path);
            task.setStatus(0); // 待处理
            task.setCreateTime(LocalDateTime.now());
            repository.save(task);
            processedFiles.add(path);
            log.info("发现新音频文件: {}", file.getName());
        }
    }

    /**
     * 提交转写任务到讯飞
     */
    public void submitTranscription(AudioTask task) throws Exception {
        String audioUrl = "file://" + task.getFilePath().replace("\\", "/");

        Map<String, Object> params = new HashMap<>();
        params.put("appId", xfAppId);
        params.put("uri", audioUrl);
        params.put("callback", xfCallback);
        params.put("spkn", 2); // 开启说话人分离

        // 构建鉴权Header
        String auth = "Bearer " + xfApiKey;
        
        HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.set("Authorization", auth);
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);

        org.springframework.http.HttpEntity<Map<String, Object>> request = 
            new org.springframework.http.HttpEntity<>(params, headers);

        try {
            String response = restTemplate.postForObject(xfAsrUrl, request, String.class);
            JsonNode json = objectMapper.readTree(response);
            
            if (json.has("code") && json.get("code").asInt() == 0) {
                String taskId = json.get("data").get("taskId").asText();
                task.setXfTaskId(taskId);
                task.setStatus(1); // 转写中
                task.setUpdateTime(LocalDateTime.now());
                repository.save(task);
                log.info("讯飞任务提交成功: taskId={}", taskId);
            } else {
                log.error("讯飞任务提交失败: {}", response);
                task.setStatus(3); // 失败
                repository.save(task);
            }
        } catch (Exception e) {
            log.error("提交讯飞任务异常", e);
            task.setStatus(3);
            repository.save(task);
        }
    }

    /**
     * 处理讯飞回调
     */
    public void handleXfCallback(Map<String, Object> callbackData) {
        String taskId = (String) callbackData.get("taskId");
        Integer status = (Integer) callbackData.get("status");
        
        Optional<AudioTask> optTask = repository.findByXfTaskId(taskId);
        if (!optTask.isPresent()) {
            log.warn("未找到任务: {}", taskId);
            return;
        }

        AudioTask task = optTask.get();
        
        if (status == 2) { // 转写完成
            // 解析 lattices
            List<Map<String, Object>> lattices = (List<Map<String, Object>>) callbackData.get("lattices");
            String mdContent = parseLattices(lattices);
            
            task.setRawContent(objectMapper.writeValueAsString(callbackData));
            task.setMdContent(mdContent);
            task.setStatus(2); // 已完成
            task.setUpdateTime(LocalDateTime.now());
            repository.save(task);
            
            log.info("转写完成: taskId={}", taskId);
            
            // 触发Dify总结
            triggerDifySummary(task);
        } else if (status == 4) { // 转写失败
            task.setStatus(3);
            task.setUpdateTime(LocalDateTime.now());
            repository.save(task);
            log.error("转写失败: taskId={}", taskId);
        }
    }

    /**
     * 解析讯飞lattices为Markdown格式
     */
    private String parseLattices(List<Map<String, Object>> lattices) {
        if (lattices == null || lattices.isEmpty()) return "";
        
        StringBuilder sb = new StringBuilder();
        Map<Integer, String> speakerTexts = new LinkedHashMap<>();
        
        for (Map<String, Object> lattice : lattices) {
            Map<String, Object> ws = (Map<String, Object>) lattice.get("ws");
            List<Map<String, Object>> cws = (List<Map<String, Object>>) ws.get("cw");
            
            Integer spk = (Integer) lattice.get("spk");
            String speaker = "说话人" + (spk != null ? spk : 0);
            
            StringBuilder text = new StringBuilder();
            for (Map<String, Object> cw : cws) {
                text.append(cw.get("w"));
            }
            
            speakerTexts.merge(spk != null ? spk : 0, text.toString(), (a, b) -> a + b);
        }
        
        // 按格式输出
        for (Map.Entry<Integer, String> entry : speakerTexts.entrySet()) {
            sb.append("**[").append("说话人").append(entry.getKey()).append("]:** ")
              .append(entry.getValue()).append("\n\n");
        }
        
        return sb.toString();
    }

    /**
     * 触发Dify工作流
     */
    public void triggerDifySummary(AudioTask task) {
        try {
            OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .build();

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("inputs", Map.of("audio_text", task.getMdContent()));
            requestBody.put("response_mode", "blocking");

            RequestBody body = RequestBody.create(
                objectMapper.writeValueAsString(requestBody),
                MediaType.parse("application/json; charset=utf-8")
            );

            Request request = new Request.Builder()
                .url(difyApiUrl)
                .addHeader("Authorization", "Bearer " + difyApiKey)
                .post(body)
                .build();

            try (Response response = client.newCall(request).execute()) {
                if (response.isSuccessful()) {
                    String respBody = response.body().string();
                    JsonNode json = objectMapper.readTree(respBody);
                    String summary = json.get("data").get("outputs").get("text").asText();
                    
                    task.setAiSummary(summary);
                    task.setUpdateTime(LocalDateTime.now());
                    repository.save(task);
                    
                    log.info("Dify总结完成: taskId={}", task.getXfTaskId());
                } else {
                    log.error("Dify调用失败: {}", response.message());
                }
            }
        } catch (Exception e) {
            log.error("Dify调用异常", e);
        }
    }

    public List<AudioTask> getAllTasks() {
        return repository.findAllByOrderByCreateTimeDesc();
    }

    public Optional<AudioTask> getTaskById(Integer id) {
        return repository.findById(id);
    }

    public List<AudioTask> getPendingTasks() {
        return repository.findByStatusOrderByCreateTimeDesc(0);
    }
}
