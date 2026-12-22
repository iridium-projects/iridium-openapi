package cc.asylum.iridium.web.openapi.controller;

import cc.asylum.iridium.core.bean.BeanPool;
import cc.asylum.iridium.web.openapi.OpenApiDefaults;
import cc.asylum.iridium.web.openapi.config.OpenApiConfig;
import cc.asylum.iridium.web.openapi.service.OpenApiService;
import cc.asylum.iridium.web.response.Response;
import cc.asylum.iridium.web.response.ResponseType;
import cc.asylum.iridium.web.response.ResponseWriter;
import cc.asylum.iridium.web.router.Request;
import cc.asylum.iridium.web.router.Router;
import cc.asylum.iridium.web.view.View;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

final class OpenApiControllerTest {

  @Test
  void servesSwaggerUiViewAndOpenApiSpec() throws Exception {
    BeanPool.initialize();
    final Router router = Router.load();

    final Response<?> uiResponse = router.dispatch(request(OpenApiDefaults.DOCS_PATH));
    assertEquals(200, uiResponse.status());
    assertEquals(ResponseType.HTML, uiResponse.responseType());
    assertEquals(View.of(OpenApiDefaults.SWAGGER_UI_VIEW), uiResponse.body());

    final ResponseWriter writer = new ResponseWriter();
    assertEquals(ResponseType.HTML.header(), writer.contentType(uiResponse));
    final String html = new String(writer.writeBody(uiResponse).unwrap(), StandardCharsets.UTF_8);
    assertTrue(html.contains("<div id=\"swagger-ui\"></div>"));
    assertTrue(html.contains(OpenApiDefaults.DOCS_PATH + OpenApiDefaults.SPEC_SUBPATH));

    final Response<?> specResponse = router.dispatch(request(OpenApiDefaults.DOCS_PATH + OpenApiDefaults.SPEC_SUBPATH));
    assertEquals(200, specResponse.status());
    assertEquals(ResponseType.JSON.header(), specResponse.headers().get("Content-Type"));
    final String spec = assertInstanceOf(String.class, specResponse.body());
    assertTrue(spec.contains("\"openapi\""));
    assertTrue(spec.contains(OpenApiDefaults.DOCS_PATH));
  }

  @Test
  void cachesGeneratedSpecAcrossRequests() {
    final OpenApiConfig config = new OpenApiConfig("Test API", "2.0.0");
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

  private static Request request(final String path) {
    return new Request("GET", path, Map.of(), Map.of(), Map.of(), null);
  }
}
