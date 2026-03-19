package com.audio.summary.entity;

import java.time.LocalDateTime;

public class AudioTask {
    private Integer id;
    private String fileName;
    private String filePath;
    private String xfTaskId;
    private Integer status; // 0:待处理, 1:转写中, 2:已完成, 3:失败
    private String rawContent;
    private String mdContent;
    private String aiSummary;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    // Getters and Setters
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getXfTaskId() { return xfTaskId; }
    public void setXfTaskId(String xfTaskId) { this.xfTaskId = xfTaskId; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getRawContent() { return rawContent; }
    public void setRawContent(String rawContent) { this.rawContent = rawContent; }
    public String getMdContent() { return mdContent; }
    public void setMdContent(String mdContent) { this.mdContent = mdContent; }
    public String getAiSummary() { return aiSummary; }
    public void setAiSummary(String aiSummary) { this.aiSummary = aiSummary; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
}
