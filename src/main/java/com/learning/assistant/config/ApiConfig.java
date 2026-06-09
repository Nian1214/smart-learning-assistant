package com.learning.assistant.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "openai")
public class ApiConfig {
    private String apiKey;
    private String apiUrl;
    private String volcAccessKey;
    private String modelName;

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getApiUrl() {
        return apiUrl;
    }

    public void setApiUrl(String apiUrl) {
        this.apiUrl = apiUrl;
    }

    public String getVolcAccessKey() { return volcAccessKey; }

    public void setVolcAccessKey(String volcAccessKey) { this.volcAccessKey = volcAccessKey; }

    public String getModelName() { return modelName; }

    public void setModelName(String modelName) { this.modelName = modelName; }
}