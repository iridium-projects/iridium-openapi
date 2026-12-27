package io.iridium4j.web.openapi.service;

import io.iridium4j.core.util.PathUtils;
import io.iridium4j.core.util.StringUtils;
import io.iridium4j.web.openapi.config.OpenApiConfig;
import io.iridium4j.web.openapi.metadata.OpenApiMetadataProvider;
import io.iridium4j.web.openapi.metadata.OpenApiOperationDoc;
import io.iridium4j.web.openapi.metadata.OpenApiTagDoc;
import io.iridium4j.web.router.Route;
import io.iridium4j.web.router.Router;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Builds an {@link OpenAPI} specification model from registered routes and compile-time OpenAPI metadata providers.
 */
@Slf4j
final class OpenApiDocumentBuilder {

  private static final Map<String, PathItem.HttpMethod> HTTP_METHODS = Arrays.stream(PathItem.HttpMethod.values())
      .collect(Collectors.toUnmodifiableMap(Enum::name, Function.identity()));

  private final Map<RouteKey, OpenApiOperationDoc> operations = new LinkedHashMap<>();
  private final Map<String, OpenApiTagDoc> tags = new LinkedHashMap<>();
  private final OpenApiOperationMapper mapper = new OpenApiOperationMapper();

  /**
   * Creates a builder populated with operation and tag metadata from the given providers.
   *
   * @param providers the OpenAPI metadata providers to register
   */
  OpenApiDocumentBuilder(final List<OpenApiMetadataProvider> providers) {
    for (final OpenApiMetadataProvider provider : providers) {
      registerProvider(provider);
    }
  }

  /**
   * Builds an {@link OpenAPI} document for the configured metadata and registered application routes.
   *
   * @param config the OpenAPI document configuration
   * @param router the application router providing registered routes
   * @return the constructed {@link OpenAPI} document
   */
  OpenAPI build(final OpenApiConfig config, final Router router) {
    final OpenAPI openApi = new OpenAPI().info(new Info()
        .title(config.title())
        .version(config.version()));

    if (!tags.isEmpty()) {
      openApi.tags(tags.values().stream().map(mapper::toTag).toList());
    }

    for (final Route route : router.getRoutes()) {
      addRoute(openApi, route);
    }

    return openApi;
  }

  private void registerProvider(final OpenApiMetadataProvider provider) {
    for (final OpenApiOperationDoc operation : provider.operations()) {
      operations.put(new RouteKey(operation.method(), operation.path()), operation);
    }

    for (final OpenApiTagDoc tag : provider.tags()) {
      mergeTag(tag);
    }
  }

  private void mergeTag(final OpenApiTagDoc tag) {
    final OpenApiTagDoc existing = tags.get(tag.name());
    if (existing == null || StringUtils.blank(existing.description())) {
      tags.put(tag.name(), tag);
    }
  }

  private void addRoute(final OpenAPI openApi, final Route route) {
    final OpenApiOperationDoc doc = operations.get(new RouteKey(route.method(), route.path()));
    if (doc != null && doc.hidden()) {
      return;
    }

    final PathItem.HttpMethod httpMethod = resolveHttpMethod(route.method());
    if (httpMethod == null) {
      log.warn("Skipping route {} {}: unsupported OpenAPI HTTP method", route.method(), route.path());
      return;
    }

    final PathItem pathItem = pathItem(openApi, route.path());
    pathItem.operation(httpMethod, mapper.toOperation(route, doc));
    openApi.path(route.path(), pathItem);
  }

  private static PathItem pathItem(final OpenAPI openApi, final String path) {
    if (openApi.getPaths() != null && openApi.getPaths().containsKey(path)) {
      return openApi.getPaths().get(path);
    }

    return new PathItem();
  }

  private static PathItem.HttpMethod resolveHttpMethod(final String method) {
    if (StringUtils.blank(method)) {
      return null;
    }

    return HTTP_METHODS.get(method.toUpperCase(Locale.ROOT));
  }

  private record RouteKey(String method, String path) {
    /**
     * Normalizes the HTTP method to uppercase and normalizes the route path.
     */
    RouteKey {
      method = method.toUpperCase(Locale.ROOT);
      path = PathUtils.normalize(path);
    }
  }
}
