package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.mapping;

import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.Map;

// Writes the engine's {from, select, map} form; no select gives a list, a select gives one object
public final class FromSelectMapWriter {

    private FromSelectMapWriter() {
    }

    public static ObjectNode of(String from, Map<String, String> select, ObjectNode map) {
        ObjectNode form = JsonNodeFactory.instance.objectNode();
        form.put("from", from);
        if (select != null) {
            ObjectNode selectNode = form.putObject("select");
            select.forEach(selectNode::put);
        }
        form.set("map", map);
        return form;
    }
}
