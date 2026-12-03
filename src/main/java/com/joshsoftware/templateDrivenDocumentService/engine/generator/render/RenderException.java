package com.joshsoftware.templateDrivenDocumentService.engine.generator.render;

import com.joshsoftware.templateDrivenDocumentService.engine.common.exception.EngineException;

// PDF rendering failed. Do not log the cause message, it may contain customer data.
public class RenderException extends EngineException {

    public RenderException(String detail, Throwable cause) {
        super(detail, cause);
    }
}
