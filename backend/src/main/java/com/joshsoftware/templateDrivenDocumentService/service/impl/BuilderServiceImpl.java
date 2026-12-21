package com.joshsoftware.templateDrivenDocumentService.service.impl;

import com.joshsoftware.templateDrivenDocumentService.config.BuilderProperties;
import com.joshsoftware.templateDrivenDocumentService.dto.response.GenerateMappingResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.ParseResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.UploadFieldDTO;
import com.joshsoftware.templateDrivenDocumentService.engine.common.definition.DocumentDefinitionParser;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.MappingGenerator;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping.RawMapping;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.structure.StructureReader;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.UploadException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.structure.UploadSource;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.UploadViolationRule;
import com.joshsoftware.templateDrivenDocumentService.service.BuilderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import tools.jackson.databind.node.ObjectNode;

import java.nio.charset.StandardCharsets;
import java.util.List;

// Size check first, then StructureReader; the upload is never logged (a sample payload holds customer data)
@Service
@RequiredArgsConstructor
public class BuilderServiceImpl implements BuilderService {

    private final BuilderProperties builderProperties;
    private final DocumentDefinitionParser documentDefinitionParser;

    @Override
    public ParseResponseDTO parse(UploadSource source, String body) {
        checkSize(body);
        List<UploadFieldDTO> fields = StructureReader.readFields(body, source).stream()
                .map(field -> new UploadFieldDTO(field.path(), field.fieldType(), field.sample()))
                .toList();
        return new ParseResponseDTO(fields);
    }

    // Loaded once through the engine's parser, so a mapping the engine can't run is never handed back
    @Override
    public GenerateMappingResponseDTO generate(RawMapping raw) {
        ObjectNode mapping = MappingGenerator.generate(raw);
        documentDefinitionParser.parseMapping(mapping.toString());
        return new GenerateMappingResponseDTO(mapping);
    }

    private void checkSize(String body) {
        DataSize limit = builderProperties.maxUploadSize();
        if (body != null && body.getBytes(StandardCharsets.UTF_8).length > limit.toBytes()) {
            UploadViolationRule rule = UploadViolationRule.TOO_LARGE;
            throw new UploadException(rule, null, rule.message(readable(limit)));
        }
    }

    // 5MB -> "5 MB", 512KB -> "512 KB"
    private static String readable(DataSize size) {
        if (size.toBytes() % DataSize.ofMegabytes(1).toBytes() == 0) {
            return size.toMegabytes() + " MB";
        }
        if (size.toBytes() % DataSize.ofKilobytes(1).toBytes() == 0) {
            return size.toKilobytes() + " KB";
        }
        return size.toBytes() + " bytes";
    }
}
