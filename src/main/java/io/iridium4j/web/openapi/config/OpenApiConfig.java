package io.iridium4j.web.openapi.config;

import io.iridium4j.config.ConfigurationProperties;
import io.iridium4j.config.Default;
import io.iridium4j.core.util.PathUtils;
import io.iridium4j.core.util.StringUtils;
import io.iridium4j.web.openapi.OpenApiDefaults;

/**
 * Configuration for the generated OpenAPI document and documentation endpoints.
 *
 * @param enabled whether the OpenAPI documentation endpoints are registered
 * @param path    base HTTP path for the Swagger UI and OpenAPI JSON endpoints
 * @param title   title of the generated document
 * @param version version of the generated document
 */
@ConfigurationProperties(OpenApiDefaults.CONFIG_PREFIX)
public record OpenApiConfig(
  @Default("true") boolean enabled,
  @Default(OpenApiDefaults.DOCS_PATH) String path,
  @Default(OpenApiDefaults.DEFAULT_TITLE) String title,
  @Default(OpenApiDefaults.DEFAULT_VERSION) String version
) {

  /**
   * Creates an enabled configuration using the default documentation path.
   *
   * @param title   title of the generated document
   * @param version version of the generated document
   * @return the OpenAPI configuration
   */
  public static OpenApiConfig of(final String title, final String version) {
    return new OpenApiConfig(true, OpenApiDefaults.DOCS_PATH, title, version);
  }

  /**
   * Returns the normalized and validated base documentation path, falling back
   * to {@link OpenApiDefaults#DOCS_PATH} when blank.
   *
   * @return the normalized documentation path
   * @throws IllegalArgumentException if the configured path contains unsafe or invalid characters
   */
  public String resolvedPath() {
    final String candidate = StringUtils.firstNonBlank(this.path, OpenApiDefaults.DOCS_PATH);
    final String normalized = PathUtils.normalize(candidate);
    this.validatePath(normalized);
    return normalized;
  }

  private void validatePath(final String value) {
    for (int i = 0; i < value.length(); i++) {
      final char ch = value.charAt(i);
      if (ch < 0x20 || ch == 0x7F || Character.isWhitespace(ch)
          || ch == '\'' || ch == '"' || ch == '`' || ch == '\\'
          || ch == '<' || ch == '>' || ch == '?' || ch == '#') {
        throw new IllegalArgumentException(
          "Unsafe character in " + OpenApiDefaults.CONFIG_PREFIX + ".path: '" + value + "'"
        );
      }
    }

    if (PathUtils.decodePath(value).isErr()) {
      throw new IllegalArgumentException(
        "Invalid " + OpenApiDefaults.CONFIG_PREFIX + ".path: '" + value + "'"
      );
    }
  }
}
