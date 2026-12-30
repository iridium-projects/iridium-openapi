package io.iridium4j.web.openapi.processor;

import io.iridium4j.codegen.Processing;
import io.iridium4j.codegen.model.Diagnostics;
import io.iridium4j.codegen.model.MergedAnnotation;
import io.iridium4j.codegen.model.MergedAnnotations;
import io.iridium4j.core.util.PathUtils;
import io.iridium4j.web.controller.RestController;
import io.iridium4j.web.controller.mapping.HttpMapping;
import io.iridium4j.web.openapi.OpenApiDefaults;
import io.iridium4j.web.openapi.annotation.OpenApi;
import io.iridium4j.web.openapi.annotation.OpenApiTag;
import io.iridium4j.web.openapi.metadata.OpenApiOperationDoc;
import io.iridium4j.web.openapi.metadata.OpenApiParameterDoc;
import io.iridium4j.web.openapi.metadata.OpenApiRequestBodyDoc;
import io.iridium4j.web.openapi.metadata.OpenApiResponseDoc;
import io.iridium4j.web.openapi.metadata.OpenApiTagDoc;
import io.iridium4j.web.processor.route.MethodMapping;
import io.iridium4j.web.processor.route.RouteWriter;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Reads OpenAPI annotations (including composed stereotypes and
 * {@code @Repeatable} tags) from controller types and handler methods into
 * compile-time metadata models using {@link MergedAnnotations}.
 */
final class OpenApiAnnotationReader {

  private OpenApiAnnotationReader() {
  }

  /**
   * Reads OpenAPI operation and tag metadata from the given controller types.
   *
   * @param controllers the controller type elements to scan
   * @param processing  the annotation processing context
   * @return the aggregated {@link OpenApiMetadata}
   */
  static OpenApiMetadata read(final Set<TypeElement> controllers, final Processing processing) {
    final List<OpenApiOperationDoc> operations = new ArrayList<>();
    final List<OpenApiTagDoc> tags = new ArrayList<>();

    for (final TypeElement controller : controllers) {
      final MergedAnnotations controllerAnns = MergedAnnotations.from(processing, controller);
      tags.addAll(readTags(controller, controllerAnns, processing));
      operations.addAll(readControllerOperations(controller, controllerAnns, processing));
    }

    return new OpenApiMetadata(operations, tags);
  }

  private static List<OpenApiOperationDoc> readControllerOperations(
      final TypeElement controller,
      final MergedAnnotations controllerAnns,
      final Processing processing) {
    final List<OpenApiOperationDoc> operations = new ArrayList<>();
    final String prefix = controllerAnns.get(RestController.class)
        .map(ann -> ann.string(OpenApiAnnotationAttributes.VALUE, ""))
        .orElse("");

    for (final ExecutableElement method : RouteWriter.handlerMethods(controller)) {
      readMethodOperation(method, prefix, processing).ifPresent(operations::add);
    }

    return operations;
  }

  private static Optional<OpenApiOperationDoc> readMethodOperation(
      final ExecutableElement method,
      final String prefix,
      final Processing processing) {
    final MergedAnnotations methodAnns = MergedAnnotations.from(processing, method);
    final Optional<MethodMapping> mapping = mappingOf(methodAnns);
    if (mapping.isEmpty()) {
      warnIfOpenApiOnUnmapped(method, methodAnns, processing);
      return Optional.empty();
    }

    final String path = PathUtils.join(prefix, mapping.get().path());
    return readOperation(method, methodAnns, mapping.get().httpMethod(), path, processing);
  }

  private static void warnIfOpenApiOnUnmapped(
      final ExecutableElement method,
      final MergedAnnotations methodAnns,
      final Processing processing) {
    if (methodAnns.isPresent(OpenApi.class)) {
      Diagnostics.warning(
          processing.messager(),
          method,
          "@OpenApi has no effect on methods without an HTTP mapping annotation");
    }
  }

  private static Optional<OpenApiOperationDoc> readOperation(
      final ExecutableElement method,
      final MergedAnnotations methodAnns,
      final String httpMethod,
      final String path,
      final Processing processing) {
    final List<MergedAnnotation> openApis = methodAnns.all(OpenApi.class);
    if (openApis.isEmpty()) {
      return Optional.empty();
    }

    final List<MergedAnnotation> entries = new ArrayList<>();
    for (final MergedAnnotation openApi : openApis) {
      entries.addAll(openApi.nestedList(OpenApiAnnotationAttributes.VALUE));
    }
    if (entries.isEmpty()) {
      return Optional.empty();
    }

    final OpenApiOperationDoc doc = new OpenApiOperationDoc(httpMethod, path);
    for (final MergedAnnotation entry : entries) {
      applyOperation(doc, method, entry, processing);
    }
    return Optional.of(doc);
  }

  private static void applyOperation(
      final OpenApiOperationDoc doc,
      final ExecutableElement method,
      final MergedAnnotation operation,
      final Processing processing) {
    applyOperationScalars(doc, operation);

    for (final String tag : operation.strings(OpenApiAnnotationAttributes.TAGS)) {
      doc.tag(tag);
    }
    for (final MergedAnnotation parameter : operation.nestedList(OpenApiAnnotationAttributes.PARAMETERS)) {
      doc.parameter(readParameter(parameter));
    }
    for (final MergedAnnotation response : operation.nestedList(OpenApiAnnotationAttributes.RESPONSES)) {
      doc.response(readResponse(response));
    }

    readRequestBody(method, operation, processing).ifPresent(doc::requestBody);
  }

  private static void applyOperationScalars(
      final OpenApiOperationDoc doc,
      final MergedAnnotation operation) {
    final String operationId = operation.string(OpenApiAnnotationAttributes.OPERATION_ID, "");
    if (!operationId.isBlank()) {
      doc.operationId(operationId);
    }

    final String summary = operation.string(OpenApiAnnotationAttributes.SUMMARY, "");
    if (!summary.isBlank()) {
      doc.summary(summary);
    }

    final String description = operation.string(OpenApiAnnotationAttributes.DESCRIPTION, "");
    if (!description.isBlank()) {
      doc.description(description);
    }

    if (operation.bool(OpenApiAnnotationAttributes.DEPRECATED, false)) {
      doc.deprecated(true);
    }

    if (operation.bool(OpenApiAnnotationAttributes.HIDDEN, false)) {
      doc.hidden(true);
    }
  }

  private static OpenApiParameterDoc readParameter(final MergedAnnotation parameter) {
    return new OpenApiParameterDoc(
            parameter.string(OpenApiAnnotationAttributes.NAME, ""),
            parameter.string(OpenApiAnnotationAttributes.IN, OpenApiDefaults.DEFAULT_PARAMETER_IN))
        .description(parameter.string(OpenApiAnnotationAttributes.DESCRIPTION, ""))
        .required(parameter.bool(OpenApiAnnotationAttributes.REQUIRED, false))
        .example(parameter.string(OpenApiAnnotationAttributes.EXAMPLE, ""))
        .deprecated(parameter.bool(OpenApiAnnotationAttributes.DEPRECATED, false));
  }

  private static OpenApiResponseDoc readResponse(final MergedAnnotation response) {
    return new OpenApiResponseDoc(
            response.string(OpenApiAnnotationAttributes.CODE, OpenApiDefaults.DEFAULT_RESPONSE_CODE))
        .description(response.string(OpenApiAnnotationAttributes.DESCRIPTION, ""))
        .mediaType(response.string(OpenApiAnnotationAttributes.MEDIA_TYPE, OpenApiDefaults.DEFAULT_MEDIA_TYPE))
        .example(response.string(OpenApiAnnotationAttributes.EXAMPLE, ""))
        .exampleName(response.string(OpenApiAnnotationAttributes.EXAMPLE_NAME, OpenApiDefaults.DEFAULT_EXAMPLE_NAME));
  }

  private static Optional<OpenApiRequestBodyDoc> readRequestBody(
      final ExecutableElement method,
      final MergedAnnotation operation,
      final Processing processing) {
    final List<MergedAnnotation> requestBodies = operation.nestedList(OpenApiAnnotationAttributes.REQUEST_BODY);
    if (requestBodies.isEmpty()) {
      return Optional.empty();
    }

    if (requestBodies.size() > 1) {
      Diagnostics.warning(
          processing.messager(),
          method,
          "@OpenApiOperation declares multiple requestBody entries; only the first is used");
    }

    final MergedAnnotation requestBody = requestBodies.getFirst();
    return Optional.of(new OpenApiRequestBodyDoc()
        .description(requestBody.string(OpenApiAnnotationAttributes.DESCRIPTION, ""))
        .required(requestBody.bool(OpenApiAnnotationAttributes.REQUIRED, true))
        .mediaType(requestBody.string(OpenApiAnnotationAttributes.MEDIA_TYPE, OpenApiDefaults.DEFAULT_MEDIA_TYPE))
        .example(requestBody.string(OpenApiAnnotationAttributes.EXAMPLE, ""))
        .exampleName(requestBody.string(OpenApiAnnotationAttributes.EXAMPLE_NAME, OpenApiDefaults.DEFAULT_EXAMPLE_NAME)));
  }

  private static List<OpenApiTagDoc> readTags(
      final TypeElement controller,
      final MergedAnnotations controllerAnns,
      final Processing processing) {
    final List<OpenApiTagDoc> tags = new ArrayList<>();

    for (final MergedAnnotation tag : controllerAnns.all(OpenApiTag.class)) {
      final String name = tag.string(OpenApiAnnotationAttributes.NAME, "");
      if (name.isBlank()) {
        Diagnostics.warning(
            processing.messager(),
            controller,
            "@OpenApiTag requires a non-blank name");
        continue;
      }
      tags.add(new OpenApiTagDoc(name)
          .description(tag.string(OpenApiAnnotationAttributes.DESCRIPTION, "")));
    }

    return tags;
  }

  private static Optional<MethodMapping> mappingOf(final MergedAnnotations methodAnns) {
    final Optional<MergedAnnotation> httpMapping = methodAnns.get(HttpMapping.class);
    if (httpMapping.isEmpty()) {
      return Optional.empty();
    }

    final String httpMethod = httpMapping.get().string("method", "");
    if (httpMethod.isEmpty()) {
      return Optional.empty();
    }
    final MergedAnnotation source = httpMapping.get().metaSource();
    final String path = source != null ? source.string(OpenApiAnnotationAttributes.VALUE, "") : "";
    return Optional.of(new MethodMapping(httpMethod, path));
  }
}
