package cc.asylum.iridium.web.openapi.controller;

import cc.asylum.iridium.web.controller.RestController;
import cc.asylum.iridium.web.controller.mapping.GET;
import cc.asylum.iridium.web.openapi.config.OpenAPIConfig;
import cc.asylum.iridium.web.openapi.service.OpenAPIService;
import cc.asylum.iridium.web.response.Response;
import cc.asylum.iridium.web.router.Router;
import cc.asylum.iridium.web.view.View;
import io.swagger.v3.core.util.Json;

/**
 * Exposes the Swagger UI and OpenAPI JSON document endpoints.
 */
@RestController("/api-docs")
public final class OpenAPIController {

  private final OpenAPIConfig config;
  private final Router router;
  private final OpenAPIService service = new OpenAPIService();
  private volatile String spec;

  /**
   * Creates the controller with the OpenAPI configuration and application router.
   *
   * @param config the OpenAPI configuration
   * @param router the application router
   */
  public OpenAPIController(final OpenAPIConfig config, final Router router) {
    this.config = config;
    this.router = router;
  }

  /**
   * Serves the Swagger UI HTML view.
   *
   * @return the HTML view response
   */
  @GET
  public Response<View> ui() {
    return Response.view("swagger-ui");
  }

  /**
   * Serves the generated OpenAPI document as pretty-printed JSON.
   *
   * @return the JSON response
   */
  @GET("/openapi.json")
  public Response<String> spec() {
    String cached = spec;
    if (cached == null) {
      cached = Json.pretty(service.buildOpenAPI(config, router));
      spec = cached;
    }

    return Response.ok()
        .header("Content-Type", "application/json")
        .body(cached);
  }
}
