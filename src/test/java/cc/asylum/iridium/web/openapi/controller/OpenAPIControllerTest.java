package cc.asylum.iridium.web.openapi.controller;

import cc.asylum.iridium.core.bean.BeanPool;
import cc.asylum.iridium.web.response.Response;
import cc.asylum.iridium.web.response.ResponseType;
import cc.asylum.iridium.web.response.ResponseWriter;
import cc.asylum.iridium.web.router.Request;
import cc.asylum.iridium.web.router.Router;
import cc.asylum.iridium.web.view.View;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OpenAPIControllerTest {

  @Test
  void servesSwaggerUiViewAndOpenApiSpec() throws Exception {
    BeanPool.initialize();
    final Router router = Router.load();

    final Response<?> uiResponse = router.dispatch(request("/api-docs"));
    assertEquals(200, uiResponse.status());
    assertEquals(ResponseType.HTML, uiResponse.responseType());
    assertEquals(View.of("swagger-ui"), uiResponse.body());

    final ResponseWriter writer = new ResponseWriter();
    assertEquals("text/html; charset=utf-8", writer.contentType(uiResponse));
    final String html = new String(writer.writeBody(uiResponse).unwrap(), StandardCharsets.UTF_8);
    assertTrue(html.contains("<div id=\"swagger-ui\"></div>"));
    assertTrue(html.contains("/api-docs/openapi.json"));

    final Response<?> specResponse = router.dispatch(request("/api-docs/openapi.json"));
    assertEquals(200, specResponse.status());
    assertEquals("application/json", specResponse.headers().get("Content-Type"));
    final String spec = assertInstanceOf(String.class, specResponse.body());
    assertTrue(spec.contains("\"openapi\""));
    assertTrue(spec.contains("/api-docs"));
  }

  private static Request request(final String path) {
    return new Request("GET", path, Map.of(), Map.of(), Map.of(), null);
  }
}
