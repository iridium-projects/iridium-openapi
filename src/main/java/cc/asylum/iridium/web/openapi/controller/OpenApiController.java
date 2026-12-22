package cc.asylum.iridium.web.openapi.controller;

import cc.asylum.iridium.web.controller.RestController;
import cc.asylum.iridium.web.controller.mapping.GET;
import cc.asylum.iridium.web.openapi.OpenApiDefaults;
import cc.asylum.iridium.web.openapi.config.OpenApiConfig;
import cc.asylum.iridium.web.openapi.service.OpenApiService;
import cc.asylum.iridium.web.response.Response;
import cc.asylum.iridium.web.response.ResponseType;
import cc.asylum.iridium.web.router.Router;
import cc.asylum.iridium.web.view.View;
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
