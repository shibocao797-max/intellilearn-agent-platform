package com.ruoyi.system.ai.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * LangGraph4j configuration: CheckpointSaver and Studio settings.
 *
 * @author edu-agent
 */
@Configuration
public class LangGraph4jConfig {

    private static final Logger log = LoggerFactory.getLogger(LangGraph4jConfig.class);

    @Value("${langgraph4j.checkpoint.type:memory}")
    private String checkpointType;

    @Value("${langgraph4j.studio.enabled:false}")
    private boolean studioEnabled;

    @Value("${langgraph4j.studio.port:9090}")
    private int studioPort;

    /**
     * Currently uses an in-memory CheckpointSaver; can later switch to MySQL.
     * MemorySaver is suitable for development; switch to MySQLSaver in production.
     */
    @Bean
    public org.bsc.langgraph4j.checkpoint.MemorySaver checkpointSaver() {
        log.info("Initializing MemorySaver (development mode), checkpoint.type={}", checkpointType);
        return new org.bsc.langgraph4j.checkpoint.MemorySaver();
    }
}
