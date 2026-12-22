package com.joshsoftware.templateDrivenDocumentService.config;

import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.structure.UploadSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Locale;

@Configuration
@EnableConfigurationProperties(BuilderProperties.class)
public class BuilderConfig implements WebMvcConfigurer {

    // ?source=sample_payload and ?source=SAMPLE_PAYLOAD both work; an unknown value still gives 400
    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, UploadSource.class, new UploadSourceConverter());
    }

    private static final class UploadSourceConverter implements Converter<String, UploadSource> {
        @Override
        public UploadSource convert(String source) {
            return UploadSource.valueOf(source.trim().toUpperCase(Locale.ROOT));
        }
    }
}
