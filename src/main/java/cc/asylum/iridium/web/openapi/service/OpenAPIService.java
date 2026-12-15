package cc.asylum.iridium.web.openapi.service;

import cc.asylum.iridium.core.result.Result;
import cc.asylum.iridium.core.util.Paths;
import cc.asylum.iridium.core.util.Strings;
import cc.asylum.iridium.web.openapi.config.OpenAPIConfig;
import cc.asylum.iridium.web.openapi.metadata.OpenApiMetadataProvider;
import cc.asylum.iridium.web.openapi.metadata.OpenApiOperationDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiParameterDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiRequestBodyDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiResponseDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiTagDoc;
import cc.asylum.iridium.web.router.Route;
import cc.asylum.iridium.web.router.Router;
import com.fasterxml.jackson.core.JsonProcessingException;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.media.XML;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.tags.Tag;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ServiceLoader;

/**
 * Builds an OpenAPI document from the registered routes and the generated
 * documentation metadata.
 */
@Slf4j
public final class OpenAPIService {

  private final Map<String, OpenApiOperationDoc> operations = new LinkedHashMap<>();
  private final List<OpenApiTagDoc> tags = new ArrayList<>();

  /**
   * Creates a service backed by the providers discovered on the classpath.
   */
  public OpenAPIService() {
    this(providers());
  }

  /**
   * Creates a service backed by the given metadata providers.
   *
   * @param providers the metadata providers
   */
  public OpenAPIService(final List<OpenApiMetadataProvider> providers) {
    for (final OpenApiMetadataProvider provider : providers) {
      for (final OpenApiOperationDoc operation : provider.operations()) {
        operations.put(key(operation.method(), operation.path()), operation);
      }

      tags.addAll(provider.tags());
    }
  }

  /**
   * Builds the OpenAPI document for the routes of the given router.
   *
   * @param openAPIConfig the document configuration
   * @param router the application router
   * @return the generated OpenAPI document
   */
  public OpenAPI buildOpenAPI(final OpenAPIConfig openAPIConfig, final Router router) {
    final OpenAPI openAPI = new OpenAPI().info(new Info()
        .title(openAPIConfig.title())
        .version(openAPIConfig.version()));

    if (!tags.isEmpty()) {
      openAPI.tags(tags.stream().map(this::tag).toList());
    }

    for (final Route route : router.getRoutes()) {
      final OpenApiOperationDoc doc = operations.get(key(route.method(), route.path()));

      if (doc != null && doc.hidden()) {
        continue;
      }

      final var methodResult = httpMethod(route.method());

      if (methodResult.isErr()) {
        log.error("Failed to find HTTP method for {}. {}", route.path(), methodResult.unwrapErr());
        continue;
      }

      final PathItem pathItem = pathItem(openAPI, route.path());
      pathItem.operation(methodResult.unwrap(), operation(route, doc));
      openAPI.path(route.path(), pathItem);
    }

    return openAPI;
  }

  private PathItem pathItem(final OpenAPI openAPI, final String path) {
    if (openAPI.getPaths() != null && openAPI.getPaths().containsKey(path)) {
      return openAPI.getPaths().get(path);
    }

    return new PathItem();
  }

  private Operation operation(final Route route, final OpenApiOperationDoc doc) {
    final Operation operation = new Operation()
        .operationId(operationId(route))
        .responses(new ApiResponses()
            .addApiResponse("200", new ApiResponse().description("OK")));

    if (doc != null) {
      apply(operation, doc);
    }

    final Map<String, Parameter> parameters = new LinkedHashMap<>();

    for (final String segment : Paths.segments(route.path())) {
      final String variable = Paths.variable(segment);
      if (variable != null && !variable.isEmpty()) {
        final Parameter parameter = new Parameter()
            .name(variable)
            .in("path")
            .required(true)
            .schema(new StringSchema());
        parameters.put(parameterKey(parameter), parameter);
      }
    }

    if (doc != null) {
      for (final OpenApiParameterDoc parameter : doc.parameters()) {
        final Parameter documented = parameter(parameter);
        final Parameter existing = parameters.get(parameterKey(documented));
        final Parameter target = existing == null ? documented : existing;

        apply(target, parameter);

        if (existing == null) {
          parameters.put(parameterKey(documented), documented);
        }
      }
    }

    for (final Parameter parameter : parameters.values()) {
      operation.addParametersItem(parameter);
    }

    return operation;
  }

  private void apply(final Operation operation, final OpenApiOperationDoc doc) {
    if (!Strings.blank(doc.operationId())) {
      operation.operationId(doc.operationId());
    }

    if (!Strings.blank(doc.summary())) {
      operation.summary(doc.summary());
    }

    if (!Strings.blank(doc.description())) {
      operation.description(doc.description());
    }

    if (!doc.tags().isEmpty()) {
      operation.tags(doc.tags());
    }

    if (doc.deprecated()) {
      operation.deprecated(Boolean.TRUE);
    }

    if (doc.requestBody() != null) {
      operation.requestBody(requestBody(doc.requestBody()));
    }

    if (!doc.responses().isEmpty()) {
      final ApiResponses responses = new ApiResponses();
      for (final OpenApiResponseDoc response : doc.responses()) {
        responses.addApiResponse(response.code(), response(response));
      }
      operation.setResponses(responses);
    }
  }

  private Parameter parameter(final OpenApiParameterDoc doc) {
    final String in = Strings.blank(doc.in()) ? "query" : doc.in().toLowerCase(Locale.ROOT);

    return new Parameter()
        .name(doc.name())
        .in(in)
        .required(doc.required() || "path".equals(in))
        .schema(new StringSchema());
  }

  private void apply(final Parameter parameter, final OpenApiParameterDoc doc) {
    if (!Strings.blank(doc.description())) {
      parameter.description(doc.description());
    }

    if (!Strings.blank(doc.example())) {
      parameter.example(value(doc.example()));
    }

    if (doc.required() || "path".equalsIgnoreCase(parameter.getIn())) {
      parameter.required(Boolean.TRUE);
    }

    if (doc.deprecated()) {
      parameter.deprecated(Boolean.TRUE);
    }
  }

  private RequestBody requestBody(final OpenApiRequestBodyDoc doc) {
    final RequestBody body = new RequestBody().required(doc.required());

    if (!Strings.blank(doc.description())) {
      body.description(doc.description());
    }

    final String contentType = contentType(doc.mediaType());
    body.content(new Content()
        .addMediaType(contentType, mediaType(contentType, doc.example(), doc.exampleName())));
    return body;
  }

  private ApiResponse response(final OpenApiResponseDoc doc) {
    final ApiResponse response = new ApiResponse()
        .description(doc.description() == null ? "" : doc.description());

    if (!Strings.blank(doc.example())) {
      final String contentType = contentType(doc.mediaType());
      response.content(new Content().addMediaType(
          contentType, mediaType(contentType, doc.example(), doc.exampleName())));
    }

    return response;
  }

  private MediaType mediaType(
      final String contentType,
      final String example,
      final String exampleName) {
    final MediaType mediaType = new MediaType();

    if (!Strings.blank(example)) {
      mediaType.addExamples(exampleName(exampleName), new Example().value(value(example)));

      if (contentType.toLowerCase(Locale.ROOT).contains("xml")) {
        mediaType.schema(new ObjectSchema().xml(new XML().name("example")));
      }
    }

    return mediaType;
  }

  private static String contentType(final String mediaType) {
    return Strings.blank(mediaType) ? "application/json" : mediaType;
  }

  private Tag tag(final OpenApiTagDoc doc) {
    final Tag tag = new Tag().name(doc.name());
    if (!Strings.blank(doc.description())) {
      tag.description(doc.description());
    }
    return tag;
  }

  private static String parameterKey(final Parameter parameter) {
    return parameter.getIn().toLowerCase(Locale.ROOT) + " " + parameter.getName();
  }

  private static String exampleName(final String name) {
    return Strings.blank(name) ? "example" : name;
  }

  private static Object value(final String example) {
    if (Strings.blank(example)) {
      return example;
    }

    try {
      return Json.mapper().readValue(example, Object.class);
    } catch (final JsonProcessingException ignored) {
      return example;
    }
  }

  private static String key(final String method, final String path) {
    return method.toUpperCase(Locale.ROOT) + " " + Paths.normalize(path);
  }

  private static List<OpenApiMetadataProvider> providers() {
    final List<OpenApiMetadataProvider> providers = new ArrayList<>();

    for (final OpenApiMetadataProvider provider : ServiceLoader.load(OpenApiMetadataProvider.class)) {
      providers.add(provider);
    }

    return providers;
  }

  private String operationId(final Route route) {
    return route.method().toLowerCase() + route.path().replaceAll("[^A-Za-z0-9]+", "_");
  }

  private Result<PathItem.HttpMethod, Exception> httpMethod(final String method) {
    return Result.of(() -> PathItem.HttpMethod.valueOf(method.toUpperCase()));
  }
}
