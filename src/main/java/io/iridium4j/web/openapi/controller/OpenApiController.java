package io.iridium4j.web.openapi.controller;

import io.iridium4j.core.condition.RequiresProperty;
import io.iridium4j.core.util.PathUtils;
import io.iridium4j.web.controller.RestController;
import io.iridium4j.web.controller.mapping.GET;
import io.iridium4j.web.openapi.OpenApiDefaults;
import io.iridium4j.web.openapi.config.OpenApiConfig;
import io.iridium4j.web.openapi.service.OpenApiService;
import io.iridium4j.web.response.Response;
import io.iridium4j.web.response.ResponseType;
import io.iridium4j.web.router.Router;
import io.iridium4j.web.view.Views;
import io.swagger.v3.core.util.Json;

/**
 * Exposes the Swagger UI and OpenAPI JSON document endpoints.
 */
@RestController("${" + OpenApiDefaults.CONFIG_PREFIX + ".path:" + OpenApiDefaults.DOCS_PATH + "}")
@RequiresProperty(name = OpenApiDefaults.CONFIG_PREFIX + ".enabled", havingValue = "true", matchIfMissing = true)
public final class OpenApiController {

  private static final String CONTENT_TYPE_HEADER = "Content-Type";
  private static final String DEFAULT_SPEC_URL_LITERAL =
    "'" + OpenApiDefaults.DOCS_PATH + OpenApiDefaults.SPEC_SUBPATH + "'";

  private final OpenApiConfig config;
  private final Router router;
  private final OpenApiService service;
  private volatile String spec;

  /**
   * Creates the controller with its configuration, router and document service.
   *
   * @param config  the OpenAPI configuration
   * @param router  the application router
   * @param service the OpenAPI document service
   */
  public OpenApiController(
    final OpenApiConfig config,
    final Router router,
    final OpenApiService service
  ) {
    this.config = config;
    this.router = router;
    this.service = service;
  }

  /**
   * Serves the Swagger UI HTML view configured for the active documentation path.
   *
   * @return the HTML view or rewritten HTML response
   */
  @GET
  public Response<?> ui() {
    final String basePath = this.config.resolvedPath();
    if (OpenApiDefaults.DOCS_PATH.equals(basePath)) {
      return Response.view(OpenApiDefaults.SWAGGER_UI_VIEW);
    }

    final String specPath = PathUtils.join(basePath, OpenApiDefaults.SPEC_SUBPATH);
    final String html = Views.current()
      .load(OpenApiDefaults.SWAGGER_UI_VIEW)
      .replace(DEFAULT_SPEC_URL_LITERAL, "'" + specPath + "'");

    return Response.html(html);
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
      .body(this.cachedSpec());
  }

  private String cachedSpec() {
    final String current = this.spec;
    if (current != null) {
      return current;
    }

    synchronized (this) {
      if (this.spec == null) {
        this.spec = Json.pretty(this.service.buildOpenApi(this.config, this.router));
      }
      return this.spec;
    }
  }
}
