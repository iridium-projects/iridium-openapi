package cc.asylum.iridium.web.openapi.service;

import cc.asylum.iridium.web.openapi.config.OpenApiConfig;
import cc.asylum.iridium.web.openapi.metadata.OpenApiMetadataProvider;
import cc.asylum.iridium.web.openapi.metadata.OpenApiOperationDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiParameterDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiRequestBodyDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiResponseDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiTagDoc;
import cc.asylum.iridium.web.response.Response;
import cc.asylum.iridium.web.router.Router;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.tags.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OpenApiDocumentBuilderTest {

  private static final OpenApiConfig CONFIG = new OpenApiConfig("Tasks API", "27.0.0");

  @Test
  void buildsInfoDerivedOperationIdsAndDefaultResponse() {
    final Router router = new Router();
    router.register("GET", "/", _ -> Response.ok("ok"));
    router.register("GET", "/api/tasks/{id}", _ -> Response.ok("ok"));

    final OpenAPI api = new OpenApiDocumentBuilder(List.of()).build(CONFIG, router);

    assertEquals("Tasks API", api.getInfo().getTitle());
    assertEquals("27.0.0", api.getInfo().getVersion());

    final Operation root = api.getPaths().get("/").getGet();
    assertEquals("get", root.getOperationId());
    assertEquals("OK", root.getResponses().get("200").getDescription());

    final Operation getTask = api.getPaths().get("/api/tasks/{id}").getGet();
    assertEquals("get_api_tasks_id", getTask.getOperationId());
    assertEquals(1, getTask.getParameters().size());
    final Parameter pathParam = getTask.getParameters().getFirst();
    assertEquals("id", pathParam.getName());
    assertEquals("path", pathParam.getIn());
    assertTrue(pathParam.getRequired());
  }

  @Test
  void mergesPathParametersAndAppliesQueryHeaderParameters() {
    final OpenApiOperationDoc doc = new OpenApiOperationDoc("GET", "/api/tasks/{id}")
        .operationId("getTask")
        .summary("Fetch a task")
        .description("Returns a single task.")
        .tag("Tasks")
        .deprecated(true)
        .parameter(new OpenApiParameterDoc("id", "path")
            .description("Task identifier")
            .required(false)
            .example("42"))
        .parameter(new OpenApiParameterDoc("verbose", "")
            .description("Include details")
            .deprecated(true))
        .parameter(new OpenApiParameterDoc("X-Trace", "header")
            .required(true)
            .example("abc"));

    final Router router = new Router();
    router.register("GET", "/api/tasks/{id}", _ -> Response.ok("ok"));

    final OpenAPI api = new OpenApiDocumentBuilder(List.of(provider(List.of(doc), List.of())))
        .build(CONFIG, router);
    final Operation operation = api.getPaths().get("/api/tasks/{id}").getGet();

    assertEquals("getTask", operation.getOperationId());
    assertEquals("Fetch a task", operation.getSummary());
    assertEquals("Returns a single task.", operation.getDescription());
    assertEquals(List.of("Tasks"), operation.getTags());
    assertTrue(operation.getDeprecated());
    assertEquals(3, operation.getParameters().size());

    final Parameter id = operation.getParameters().get(0);
    assertEquals("id", id.getName());
    assertEquals("path", id.getIn());
    assertTrue(id.getRequired());
    assertEquals("Task identifier", id.getDescription());
    assertEquals(42, id.getExample());

    final Parameter verbose = operation.getParameters().get(1);
    assertEquals("verbose", verbose.getName());
    assertEquals("query", verbose.getIn());
    assertNull(verbose.getRequired());
    assertTrue(verbose.getDeprecated());

    final Parameter trace = operation.getParameters().get(2);
    assertEquals("X-Trace", trace.getName());
    assertEquals("header", trace.getIn());
    assertTrue(trace.getRequired());
    assertEquals("abc", trace.getExample());
  }

  @Test
  void skipsHiddenOperationsAndUnsupportedHttpMethods() {
    final OpenApiOperationDoc hidden = new OpenApiOperationDoc("GET", "/internal").hidden(true);
    final Router router = new Router();
    router.register("GET", "/internal", _ -> Response.ok("ok"));
    router.register("PUSH", "/stream", _ -> Response.ok("ok"));
    router.register("GET", "/public", _ -> Response.ok("ok"));

    final OpenAPI api = new OpenApiDocumentBuilder(List.of(provider(List.of(hidden), List.of())))
        .build(CONFIG, router);

    assertFalse(api.getPaths().containsKey("/internal"));
    assertFalse(api.getPaths().containsKey("/stream"));
    assertNotNull(api.getPaths().get("/public").getGet());
  }

  @Test
  void mapsRequestBodyResponsesJsonPlainExamplesAndXmlHint() {
    final OpenApiOperationDoc doc = new OpenApiOperationDoc("POST", "/api/tasks")
        .requestBody(new OpenApiRequestBodyDoc()
            .description("Task payload")
            .required(false)
            .mediaType("application/xml")
            .example("<task/>")
            .exampleName("taskXml"))
        .response(new OpenApiResponseDoc("201")
            .description("Created task")
            .example("{\"id\":1,\"title\":\"Write tests\"}")
            .exampleName("created"))
        .response(new OpenApiResponseDoc("400")
            .description("Invalid payload"));

    final Router router = new Router();
    router.register("POST", "/api/tasks", _ -> Response.ok("ok"));

    final OpenAPI api = new OpenApiDocumentBuilder(List.of(provider(List.of(doc), List.of())))
        .build(CONFIG, router);
    final Operation operation = api.getPaths().get("/api/tasks").getPost();

    assertFalse(operation.getRequestBody().getRequired());
    assertEquals("Task payload", operation.getRequestBody().getDescription());
    final MediaType xmlMedia = operation.getRequestBody().getContent().get("application/xml");
    assertNotNull(xmlMedia);
    assertEquals("<task/>", xmlMedia.getExamples().get("taskXml").getValue());
    assertEquals("taskXml", xmlMedia.getSchema().getXml().getName());

    assertNull(operation.getResponses().get("200"));
    final ApiResponse created = operation.getResponses().get("201");
    assertEquals("Created task", created.getDescription());
    final Object jsonValue = created.getContent().get("application/json").getExamples().get("created").getValue();
    final Map<?, ?> map = assertInstanceOf(Map.class, jsonValue);
    assertEquals(1, map.get("id"));
    assertEquals("Write tests", map.get("title"));

    final ApiResponse badRequest = operation.getResponses().get("400");
    assertEquals("Invalid payload", badRequest.getDescription());
    assertNull(badRequest.getContent());
  }

  @Test
  void deduplicatesTagsAcrossProvidersAndPrefersNonBlankDescription() {
    final OpenApiMetadataProvider first = provider(
        List.of(),
        List.of(new OpenApiTagDoc("Tasks"), new OpenApiTagDoc("Admin").description("Admin ops")));
    final OpenApiMetadataProvider second = provider(
        List.of(),
        List.of(
            new OpenApiTagDoc("Tasks").description("Task management"),
            new OpenApiTagDoc("Admin").description("Ignored duplicate")));

    final OpenAPI api = new OpenApiDocumentBuilder(List.of(first, second)).build(CONFIG, new Router());

    assertEquals(2, api.getTags().size());
    final Tag tasks = api.getTags().get(0);
    assertEquals("Tasks", tasks.getName());
    assertEquals("Task management", tasks.getDescription());

    final Tag admin = api.getTags().get(1);
    assertEquals("Admin", admin.getName());
    assertEquals("Admin ops", admin.getDescription());
  }

  private static OpenApiMetadataProvider provider(
      final List<OpenApiOperationDoc> operations,
      final List<OpenApiTagDoc> tags) {
    return new OpenApiMetadataProvider() {
      @Override
      public List<OpenApiOperationDoc> operations() {
        return operations;
      }

      @Override
      public List<OpenApiTagDoc> tags() {
        return tags;
      }
    };
  }
}
