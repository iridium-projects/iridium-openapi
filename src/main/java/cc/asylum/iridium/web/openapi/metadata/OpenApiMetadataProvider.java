package cc.asylum.iridium.web.openapi.metadata;

import java.util.List;

/**
 * Supplies documentation metadata for the routes registered by an application.
 * Implementations are generated at compile time and discovered through
 * {@link java.util.ServiceLoader}.
 */
public interface OpenApiMetadataProvider {

  /**
   * Documentation for the operations of the application.
   */
  List<OpenApiOperationDoc> operations();

  /**
   * Documentation for tags referenced by operations.
   */
  default List<OpenApiTagDoc> tags() {
    return List.of();
  }
}
