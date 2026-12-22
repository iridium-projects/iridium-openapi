package cc.asylum.iridium.web.openapi;

/**
 * Shared defaults and endpoint constants for the OpenAPI extension.
 */
public final class OpenApiDefaults {

  public static final String CONFIG_PREFIX = "iridium.openapi";
  public static final String DEFAULT_TITLE = "Iridium API";
  public static final String DEFAULT_VERSION = "1.0.0";

  public static final String DOCS_PATH = "/api-docs";
  public static final String SPEC_SUBPATH = "/openapi.json";
  public static final String SWAGGER_UI_VIEW = "swagger-ui";

  public static final String DEFAULT_MEDIA_TYPE = "application/json";
  public static final String DEFAULT_EXAMPLE_NAME = "example";
  public static final String DEFAULT_RESPONSE_CODE = "200";
  public static final String DEFAULT_RESPONSE_DESCRIPTION = "OK";
  public static final String DEFAULT_PARAMETER_IN = "query";
  public static final String PATH_PARAMETER_IN = "path";

  private OpenApiDefaults() {
  }
}
