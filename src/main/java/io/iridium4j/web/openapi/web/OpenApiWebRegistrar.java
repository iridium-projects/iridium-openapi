package io.iridium4j.web.openapi.web;

import io.iridium4j.codegen.ServiceProvider;
import io.iridium4j.core.annotation.Internal;
import io.iridium4j.core.bean.BeanPool;
import io.iridium4j.core.util.PathUtils;
import io.iridium4j.web.openapi.OpenApiDefaults;
import io.iridium4j.web.openapi.config.OpenApiConfig;
import io.iridium4j.web.openapi.controller.OpenApiController;
import io.iridium4j.web.router.Router;
import io.iridium4j.web.webserver.WebRegistrar;

/**
 * Dynamically registers the OpenAPI Swagger UI and JSON specification routes
 * according to {@link OpenApiConfig}.
 */
@Internal
@ServiceProvider
public final class OpenApiWebRegistrar implements WebRegistrar {

  @Override
  public void register(final Router router, final BeanPool pool) {
    final OpenApiConfig config = pool.get(OpenApiConfig.class);
    if (!config.enabled()) {
      return;
    }

    final String basePath = config.resolvedPath();
    final String specPath = PathUtils.join(basePath, OpenApiDefaults.SPEC_SUBPATH);
    final OpenApiController controller = pool.get(OpenApiController.class);

    router.register("GET", basePath, ignored -> controller.ui());
    router.register("GET", specPath, ignored -> controller.spec());
  }
}
