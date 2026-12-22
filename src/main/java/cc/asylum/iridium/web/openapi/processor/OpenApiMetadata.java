package cc.asylum.iridium.web.openapi.processor;

import cc.asylum.iridium.web.openapi.metadata.OpenApiOperationDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiTagDoc;

import java.util.List;

record OpenApiMetadata(List<OpenApiOperationDoc> operations, List<OpenApiTagDoc> tags) {

  boolean isEmpty() {
    return operations.isEmpty() && tags.isEmpty();
  }
}
