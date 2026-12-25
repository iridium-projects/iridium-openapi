package io.iridium4j.web.openapi.processor;

import io.iridium4j.web.openapi.metadata.OpenApiOperationDoc;
import io.iridium4j.web.openapi.metadata.OpenApiTagDoc;

import java.util.List;

record OpenApiMetadata(List<OpenApiOperationDoc> operations, List<OpenApiTagDoc> tags) {

  boolean isEmpty() {
    return operations.isEmpty() && tags.isEmpty();
  }
}
