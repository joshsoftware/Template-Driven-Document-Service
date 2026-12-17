package com.joshsoftware.templateDrivenDocumentService.config;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

// Registers the template admin settings (tdds.admin.*) and the admin password encoder.
@Configuration
@EnableConfigurationProperties(AdminProperties.class)
public class AdminConfig {

    // Admin passwords are stored as BCrypt hashes only
    @Bean
    public PasswordEncoder adminPasswordEncoder() {
        return new BCryptPasswordEncoder(AdminConstants.BCRYPT_STRENGTH);
    }
}
