package com.joshsoftware.templateDrivenDocumentService.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

// Registers the template admin settings (tdds.admin.*).
@Configuration
@EnableConfigurationProperties(AdminProperties.class)
public class AdminConfig {
}
