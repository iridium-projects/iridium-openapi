package io.iridium4j.web.openapi.controller;

import io.iridium4j.web.controller.RestController;
import io.iridium4j.web.controller.mapping.GET;
import io.iridium4j.web.openapi.OpenApiDefaults;
import io.iridium4j.web.openapi.config.OpenApiConfig;
import io.iridium4j.web.openapi.service.OpenApiService;
import io.iridium4j.web.response.Response;
import io.iridium4j.web.response.ResponseType;
import io.iridium4j.web.router.Router;
import io.iridium4j.web.view.View;
import io.swagger.v3.core.util.Json;

/**
 * Exposes the Swagger UI and OpenAPI JSON document endpoints.
 */
@RestController(OpenApiDefaults.DOCS_PATH)
public final class OpenApiController {

  private static final String CONTENT_TYPE_HEADER = "Content-Type";

  private final OpenApiConfig config;
  private final Router router;
  private final OpenApiService service;
  private volatile String spec;

  /**
   * Creates the controller with its configuration, router and document service.
   *
   * @param config the OpenAPI configuration
   * @param router the application router
   * @param service the OpenAPI document service
   */
  public OpenApiController(
      final OpenApiConfig config,
      final Router router,
      final OpenApiService service) {
    this.config = config;
    this.router = router;
    this.service = service;
  }

  /**
   * Serves the Swagger UI HTML view.
   *
   * @return the HTML view response
   */
  @GET
  public Response<View> ui() {
    return Response.view(OpenApiDefaults.SWAGGER_UI_VIEW);
  }

  /**
   * Serves the generated OpenAPI document as pretty-printed JSON.
   *
   * @return the JSON response
   */
  @GET(OpenApiDefaults.SPEC_SUBPATH)
  public Response<String> spec() {
    return Response.ok()
        .header(CONTENT_TYPE_HEADER, ResponseType.JSON.header())
        .body(cachedSpec());
  }

  private String cachedSpec() {
    final String current = spec;
    if (current != null) {
      return current;
    }

    synchronized (this) {
      if (spec == null) {
        spec = Json.pretty(service.buildOpenApi(config, router));
      }
      return spec;
    }
  }
}
