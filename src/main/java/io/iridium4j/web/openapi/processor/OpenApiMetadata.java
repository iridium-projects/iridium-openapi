package io.iridium4j.web.openapi.processor;

import io.iridium4j.web.openapi.metadata.OpenApiOperationDoc;
import io.iridium4j.web.openapi.metadata.OpenApiTagDoc;

import java.util.List;

/**
 * Aggregated OpenAPI operation and tag documentation collected during annotation processing.
 *
 * @param operations the documented OpenAPI operations
 * @param tags       the documented OpenAPI tags
 */
record OpenApiMetadata(List<OpenApiOperationDoc> operations, List<OpenApiTagDoc> tags) {

  /**
   * Returns whether no operations or tags were collected.
   *
   * @return {@code true} if both {@code operations} and {@code tags} are empty, {@code false} otherwise
   */
  boolean isEmpty() {
    return operations.isEmpty() && tags.isEmpty();
  }
}
