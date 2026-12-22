package cc.asylum.iridium.web.openapi.service;

import cc.asylum.iridium.core.component.Component;
import cc.asylum.iridium.web.openapi.config.OpenApiConfig;
import cc.asylum.iridium.web.openapi.metadata.OpenApiMetadataProvider;
import cc.asylum.iridium.web.router.Router;
import io.swagger.v3.oas.models.OpenAPI;

import java.util.List;
import java.util.ServiceLoader;

/**
 * Builds an OpenAPI document from the registered routes and the generated
 * documentation metadata.
 */
@Component
public final class OpenApiService {

  private final OpenApiDocumentBuilder builder;

  /**
   * Creates a service backed by the metadata providers discovered on the
   * classpath.
   */
  public OpenApiService() {
    final List<OpenApiMetadataProvider> providers = ServiceLoader.load(OpenApiMetadataProvider.class)
        .stream()
        .map(ServiceLoader.Provider::get)
        .toList();
    this.builder = new OpenApiDocumentBuilder(providers);
  }

  /**
   * Builds the OpenAPI document for the routes of the given router.
   *
   * @param config the document configuration
   * @param router the application router
   * @return the generated OpenAPI document
   */
  public OpenAPI buildOpenApi(final OpenApiConfig config, final Router router) {
    return builder.build(config, router);
  }
}
