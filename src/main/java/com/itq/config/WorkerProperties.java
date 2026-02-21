package com.itq.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "worker")
@Getter
@Setter
public class WorkerProperties {
    private int batchSize = 100;
    private long submitIntervalMs = 60000;
    private long approveIntervalMs = 60000;
}