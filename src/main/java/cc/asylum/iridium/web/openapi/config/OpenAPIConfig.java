package cc.asylum.iridium.web.openapi.config;

import cc.asylum.iridium.config.ConfigurationProperties;
import cc.asylum.iridium.config.Default;

/**
 * Configuration for the generated OpenAPI document and its Swagger UI.
 *
 * @param path path where the Swagger UI is served, defaulting to
 *     {@code /api-docs}
 * @param title title of the generated document
 * @param version version of the generated document
 */
@ConfigurationProperties("iridium.openapi")
public record OpenAPIConfig(
    @Default("/api-docs") String path,
    @Default("Iridium API") String title,
    @Default("1.0.0") String version) {
}
