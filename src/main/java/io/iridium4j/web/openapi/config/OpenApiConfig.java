package io.iridium4j.web.openapi.config;

import io.iridium4j.config.ConfigurationProperties;
import io.iridium4j.config.Default;
import io.iridium4j.web.openapi.OpenApiDefaults;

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
