package cc.asylum.iridium.web.openapi.config;

import cc.asylum.iridium.config.ConfigurationProperties;
import cc.asylum.iridium.config.Default;
import cc.asylum.iridium.web.openapi.OpenApiDefaults;

/**
 * Configuration for the generated OpenAPI document.
 *
 * @param title title of the generated document
 * @param version version of the generated document
 */
@ConfigurationProperties(OpenApiDefaults.CONFIG_PREFIX)
public record OpenApiConfig(
    @Default(OpenApiDefaults.DEFAULT_TITLE) String title,
    @Default(OpenApiDefaults.DEFAULT_VERSION) String version) {
}
