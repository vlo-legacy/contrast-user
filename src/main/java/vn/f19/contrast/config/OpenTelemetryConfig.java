package vn.f19.contrast.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;

/**
 * OpenTelemetry configuration for tracing
 */
@Configuration
public class OpenTelemetryConfig {

    private static final Logger logger = LoggerFactory.getLogger(OpenTelemetryConfig.class);

    @Value("${management.otlp.tracing.endpoint:http://localhost:4317}")
    private String otlpEndpoint;

    @Value("${spring.application.name:contrast-user}")
    private String serviceName;

    /**
     * Log OpenTelemetry configuration on startup
     */
    @PostConstruct
    public void logConfiguration() {
        logger.info("OpenTelemetry Configuration:");
        logger.info("Service name: {}", serviceName);
        logger.info("OTLP endpoint: {}", otlpEndpoint);
        logger.info("OpenTelemetry tracing is enabled");
    }
} 