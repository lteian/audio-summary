package com.audio.summary.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${recording.local.path}")
    private String recordingPath;

    /**
     * 将本地录音目录映射为 Web 可访问路径
     * 访问: /api/audio/filename.mp3
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String absolutePath = "file:" + recordingPath.replace("\\", "/");
        registry.addResourceHandler("/api/audio/**")
            .addResourceLocations(absolutePath);
    }
}
