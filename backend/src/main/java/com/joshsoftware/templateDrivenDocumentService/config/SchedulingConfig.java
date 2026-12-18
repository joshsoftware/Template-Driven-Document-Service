package com.joshsoftware.templateDrivenDocumentService.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Turns on @Scheduled jobs (DocumentExpiryScheduler, DocumentCleanupScheduler)
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
