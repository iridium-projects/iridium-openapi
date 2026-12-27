package io.iridium4j.web.openapi.controller;

import io.iridium4j.config.Environment;
import io.iridium4j.core.bean.BeanPool;
import io.iridium4j.web.openapi.OpenApiDefaults;
import io.iridium4j.web.openapi.config.OpenApiConfig;
import io.iridium4j.web.openapi.service.OpenApiService;
import io.iridium4j.web.response.Response;
import io.iridium4j.web.response.ResponseType;
import io.iridium4j.web.response.ResponseWriter;
import io.iridium4j.web.router.Request;
import io.iridium4j.web.router.Router;
import io.iridium4j.web.view.View;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

final class OpenApiControllerTest {

  @Test
  void servesSwaggerUiViewAndOpenApiSpec() throws Exception {
    final Router router = this.loadRouter(Map.of());

    final Response<?> uiResponse = router.dispatch(this.request(OpenApiDefaults.DOCS_PATH));
    assertEquals(200, uiResponse.status());
    assertEquals(ResponseType.HTML, uiResponse.responseType());
    assertEquals(View.of(OpenApiDefaults.SWAGGER_UI_VIEW), uiResponse.body());

    final ResponseWriter writer = new ResponseWriter();
    assertEquals(ResponseType.HTML.header(), writer.contentType(uiResponse));
    final String html = new String(writer.writeBody(uiResponse).unwrap(), StandardCharsets.UTF_8);
    assertTrue(html.contains("<div id=\"swagger-ui\"></div>"));
    assertTrue(html.contains(OpenApiDefaults.DOCS_PATH + OpenApiDefaults.SPEC_SUBPATH));

    final Response<?> specResponse = router.dispatch(this.request(OpenApiDefaults.DOCS_PATH + OpenApiDefaults.SPEC_SUBPATH));
    assertEquals(200, specResponse.status());
    assertEquals(ResponseType.JSON.header(), specResponse.headers().get("Content-Type"));
    final String spec = assertInstanceOf(String.class, specResponse.body());
    assertTrue(spec.contains("\"openapi\""));
    assertTrue(spec.contains(OpenApiDefaults.DOCS_PATH));
  }

  @Test
  void disablesRoutesWhenOpenApiEnabledIsFalse() throws Exception {
    final Router router = this.loadRouter(Map.of("iridium.openapi.enabled", "false"));

    assertTrue(router.getRoutes().isEmpty());
    assertEquals(404, router.dispatch(this.request(OpenApiDefaults.DOCS_PATH)).status());
    assertEquals(404, router.dispatch(this.request(OpenApiDefaults.DOCS_PATH + OpenApiDefaults.SPEC_SUBPATH)).status());
  }

  @Test
  void honoursCustomOpenApiPathAndRewritesSwaggerUiSpecUrl() throws Exception {
    final Router router = this.loadRouter(Map.of("iridium.openapi.path", "/custom-docs"));

    assertEquals(404, router.dispatch(this.request(OpenApiDefaults.DOCS_PATH)).status());
    assertEquals(404, router.dispatch(this.request(OpenApiDefaults.DOCS_PATH + OpenApiDefaults.SPEC_SUBPATH)).status());

    final Response<?> uiResponse = router.dispatch(this.request("/custom-docs"));
    assertEquals(200, uiResponse.status());
    assertEquals(ResponseType.HTML, uiResponse.responseType());
    final String uiBody = assertInstanceOf(String.class, uiResponse.body());
    assertTrue(uiBody.contains("'/custom-docs/openapi.json'"));
    assertFalse(uiBody.contains("'/api-docs/openapi.json'"));

    final ResponseWriter writer = new ResponseWriter();
    assertEquals(ResponseType.HTML.header(), writer.contentType(uiResponse));
    final String rendered = new String(writer.writeBody(uiResponse).unwrap(), StandardCharsets.UTF_8);
    assertTrue(rendered.contains("'/custom-docs/openapi.json'"));

    final Response<?> specResponse = router.dispatch(this.request("/custom-docs/openapi.json"));
    assertEquals(200, specResponse.status());
    assertEquals(ResponseType.JSON.header(), specResponse.headers().get("Content-Type"));
    final String spec = assertInstanceOf(String.class, specResponse.body());
    assertTrue(spec.contains("\"openapi\""));
    assertTrue(spec.contains("/custom-docs"));
  }

  @Test
  void normalizesCustomOpenApiPath() throws Exception {
    final Router router = this.loadRouter(Map.of("iridium.openapi.path", "internal/docs/"));

    final Response<?> uiResponse = router.dispatch(this.request("/internal/docs"));
    assertEquals(200, uiResponse.status());
    final String uiBody = assertInstanceOf(String.class, uiResponse.body());
    assertTrue(uiBody.contains("'/internal/docs/openapi.json'"));

    final Response<?> specResponse = router.dispatch(this.request("/internal/docs/openapi.json"));
    assertEquals(200, specResponse.status());
  }

  @ParameterizedTest
  @ValueSource(strings = {
    "/docs'alert(1)",
    "/docs\"bad",
    "/docs`bad",
    "/docs\\escape",
    "/docs<script>",
    "/docs>bad",
    "/docs\r\nHeader: x",
    "/docs with space",
    "/docs?query=1",
    "/docs#frag",
    "/../secret",
    "/docs//double"
  })
  void rejectsUnsafeOpenApiPaths(final String unsafePath) {
    final BeanPool pool = this.createPool(Map.of("iridium.openapi.path", unsafePath));
    assertThrows(IllegalArgumentException.class, () -> Router.load(pool));

    final OpenApiConfig config = new OpenApiConfig(true, unsafePath, "Test API", "1.0.0");
    final OpenApiController controller = new OpenApiController(config, mock(Router.class), mock(OpenApiService.class));
    assertThrows(IllegalArgumentException.class, controller::ui);
  }

  @Test
  void cachesGeneratedSpecAcrossRequests() {
    final OpenApiConfig config = OpenApiConfig.of("Test API", "2.0.0");
    final Router router = mock(Router.class);
    final OpenApiService service = mock(OpenApiService.class);
    when(service.buildOpenApi(config, router))
      .thenReturn(new OpenAPI().info(new Info().title("Test API").version("2.0.0")));

    final OpenApiController controller = new OpenApiController(config, router, service);
    final Response<String> first = controller.spec();
    final Response<String> second = controller.spec();

    assertEquals(first.body(), second.body());
    assertTrue(first.body().contains("\"Test API\""));
    verify(service, times(1)).buildOpenApi(config, router);
  }

  private Router loadRouter(final Map<String, String> properties) {
    return Router.load(this.createPool(properties));
  }

  private BeanPool createPool(final Map<String, String> properties) {
    final BeanPool pool = BeanPool.create();
    pool.loadRegistrars(Thread.currentThread().getContextClassLoader());
    pool.replace(Environment.class, Environment.of(properties));
    pool.ready();
    return pool;
  }

  private Request request(final String path) {
    return new Request("GET", path, Map.of(), Map.of(), Map.of(), null);
  }
}
