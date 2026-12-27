package io.iridium4j.web.openapi.service;

import io.iridium4j.core.util.PathUtils;
import io.iridium4j.core.util.StringUtils;
import io.iridium4j.web.openapi.OpenApiDefaults;
import io.iridium4j.web.openapi.metadata.OpenApiOperationDoc;
import io.iridium4j.web.openapi.metadata.OpenApiParameterDoc;
import io.iridium4j.web.openapi.metadata.OpenApiRequestBodyDoc;
import io.iridium4j.web.openapi.metadata.OpenApiResponseDoc;
import io.iridium4j.web.openapi.metadata.OpenApiTagDoc;
import io.iridium4j.web.router.Route;
import com.fasterxml.jackson.core.JsonProcessingException;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.examples.Example;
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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Maps Iridium {@link Route} definitions and OpenAPI metadata models into Swagger {@link Operation} and {@link Tag} objects.
 */
final class OpenApiOperationMapper {

  private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^A-Za-z0-9]+");
  private static final String XML_MEDIA_TOKEN = "xml";

  /**
   * Builds an OpenAPI {@link Operation} for the given route, applying optional compile-time documentation.
   *
   * @param route the registered HTTP route
   * @param doc   the optional compile-time operation documentation, or {@code null}
   * @return the mapped OpenAPI {@link Operation}
   */
  Operation toOperation(final Route route, final OpenApiOperationDoc doc) {
    final Operation operation = new Operation()
        .operationId(defaultOperationId(route))
        .responses(new ApiResponses().addApiResponse(
            OpenApiDefaults.DEFAULT_RESPONSE_CODE,
            new ApiResponse().description(OpenApiDefaults.DEFAULT_RESPONSE_DESCRIPTION)));

    if (doc != null) {
      applyOperationDoc(operation, doc);
    }

    final Map<ParameterKey, Parameter> parameters = extractPathParameters(route.path());
    if (doc != null) {
      mergeDocumentedParameters(parameters, doc.parameters());
    }

    for (final Parameter parameter : parameters.values()) {
      operation.addParametersItem(parameter);
    }

    return operation;
  }

  /**
   * Converts a compile-time tag documentation record into an OpenAPI {@link Tag}.
   *
   * @param doc the tag documentation
   * @return the mapped OpenAPI {@link Tag}
   */
  Tag toTag(final OpenApiTagDoc doc) {
    final Tag tag = new Tag().name(doc.name());
    if (!StringUtils.blank(doc.description())) {
      tag.description(doc.description());
    }
    return tag;
  }

  private void applyOperationDoc(final Operation operation, final OpenApiOperationDoc doc) {
    if (!StringUtils.blank(doc.operationId())) {
      operation.operationId(doc.operationId());
    }
    if (!StringUtils.blank(doc.summary())) {
      operation.summary(doc.summary());
    }
    if (!StringUtils.blank(doc.description())) {
      operation.description(doc.description());
    }
    if (!doc.tags().isEmpty()) {
      operation.tags(doc.tags());
    }
    if (doc.deprecated()) {
      operation.deprecated(Boolean.TRUE);
    }
    if (doc.requestBody() != null) {
      operation.requestBody(buildRequestBody(doc.requestBody()));
    }
    if (!doc.responses().isEmpty()) {
      operation.setResponses(buildResponses(doc.responses()));
    }
  }

  private Map<ParameterKey, Parameter> extractPathParameters(final String path) {
    final Map<ParameterKey, Parameter> parameters = new LinkedHashMap<>();

    for (final String segment : PathUtils.segments(path)) {
      final String variable = PathUtils.variable(segment);
      if (StringUtils.blank(variable)) {
        continue;
      }

      final Parameter parameter = createParameter(variable, OpenApiDefaults.PATH_PARAMETER_IN)
          .required(Boolean.TRUE);
      parameters.put(new ParameterKey(OpenApiDefaults.PATH_PARAMETER_IN, variable), parameter);
    }

    return parameters;
  }

  private void mergeDocumentedParameters(
      final Map<ParameterKey, Parameter> parameters,
      final List<OpenApiParameterDoc> docs) {
    for (final OpenApiParameterDoc doc : docs) {
      final String in = normalizeLocation(doc.in());
      final ParameterKey key = new ParameterKey(in, doc.name());
      final Parameter target = parameters.computeIfAbsent(key, _ -> createParameter(doc.name(), in));
      applyParameterDoc(target, doc, in);
    }
  }

  private static Parameter createParameter(final String name, final String in) {
    return new Parameter()
        .name(name)
        .in(in)
        .schema(new StringSchema());
  }

  private void applyParameterDoc(
      final Parameter parameter,
      final OpenApiParameterDoc doc,
      final String in) {
    if (!StringUtils.blank(doc.description())) {
      parameter.description(doc.description());
    }
    if (!StringUtils.blank(doc.example())) {
      parameter.example(parseExampleValue(doc.example()));
    }
    if (doc.required() || OpenApiDefaults.PATH_PARAMETER_IN.equals(in)) {
      parameter.required(Boolean.TRUE);
    }
    if (doc.deprecated()) {
      parameter.deprecated(Boolean.TRUE);
    }
  }

  private ApiResponses buildResponses(final List<OpenApiResponseDoc> docs) {
    final ApiResponses responses = new ApiResponses();
    for (final OpenApiResponseDoc doc : docs) {
      responses.addApiResponse(doc.code(), buildResponse(doc));
    }
    return responses;
  }

  private RequestBody buildRequestBody(final OpenApiRequestBodyDoc doc) {
    final RequestBody body = new RequestBody().required(doc.required());
    if (!StringUtils.blank(doc.description())) {
      body.description(doc.description());
    }

    final String contentType = resolveContentType(doc.mediaType());
    body.content(new Content()
        .addMediaType(contentType, buildMediaType(contentType, doc.example(), doc.exampleName())));
    return body;
  }

  private ApiResponse buildResponse(final OpenApiResponseDoc doc) {
    final ApiResponse response = new ApiResponse()
        .description(doc.description() == null ? "" : doc.description());
    if (StringUtils.blank(doc.example())) {
      return response;
    }

    final String contentType = resolveContentType(doc.mediaType());
    response.content(new Content()
        .addMediaType(contentType, buildMediaType(contentType, doc.example(), doc.exampleName())));
    return response;
  }

  private MediaType buildMediaType(
      final String contentType,
      final String example,
      final String exampleName) {
    final MediaType mediaType = new MediaType();
    if (StringUtils.blank(example)) {
      return mediaType;
    }

    final String name = resolveExampleName(exampleName);
    mediaType.addExamples(name, new Example().value(parseExampleValue(example)));

    if (contentType.toLowerCase(Locale.ROOT).contains(XML_MEDIA_TOKEN)) {
      mediaType.schema(new ObjectSchema().xml(new XML().name(name)));
    }

    return mediaType;
  }

  private static String defaultOperationId(final Route route) {
    final String method = route.method().toLowerCase(Locale.ROOT);
    final String sanitized = StringUtils.trim(NON_ALPHANUMERIC.matcher(route.path()).replaceAll("_"), '_');
    return sanitized.isEmpty() ? method : method + "_" + sanitized;
  }

  private static String normalizeLocation(final String in) {
    return StringUtils.blank(in) ? OpenApiDefaults.DEFAULT_PARAMETER_IN : in.toLowerCase(Locale.ROOT);
  }

  private static String resolveContentType(final String mediaType) {
    return StringUtils.firstNonBlank(mediaType, OpenApiDefaults.DEFAULT_MEDIA_TYPE);
  }

  private static String resolveExampleName(final String name) {
    return StringUtils.firstNonBlank(name, OpenApiDefaults.DEFAULT_EXAMPLE_NAME);
  }

  private static Object parseExampleValue(final String example) {
    if (StringUtils.blank(example)) {
      return example;
    }

    try {
      return Json.mapper().readValue(example, Object.class);
    } catch (final JsonProcessingException ignored) {
      return example;
    }
  }

  private record ParameterKey(String in, String name) {
    /**
     * Normalizes the parameter location to lowercase.
     */
    ParameterKey {
      in = in.toLowerCase(Locale.ROOT);
    }
  }
}
