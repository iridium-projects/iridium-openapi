package io.iridium4j.web.openapi.processor;

import io.iridium4j.codegen.Processing;
import io.iridium4j.codegen.model.Diagnostics;
import io.iridium4j.codegen.model.Mirrors;
import io.iridium4j.core.util.PathUtils;
import io.iridium4j.web.controller.RestController;
import io.iridium4j.web.controller.mapping.HttpMapping;
import io.iridium4j.web.openapi.OpenApiDefaults;
import io.iridium4j.web.openapi.annotation.OpenApi;
import io.iridium4j.web.openapi.annotation.OpenApiTag;
import io.iridium4j.web.openapi.annotation.OpenApiTags;
import io.iridium4j.web.openapi.metadata.OpenApiOperationDoc;
import io.iridium4j.web.openapi.metadata.OpenApiParameterDoc;
import io.iridium4j.web.openapi.metadata.OpenApiRequestBodyDoc;
import io.iridium4j.web.openapi.metadata.OpenApiResponseDoc;
import io.iridium4j.web.openapi.metadata.OpenApiTagDoc;
import io.iridium4j.web.processor.route.MethodMapping;
import io.iridium4j.web.processor.route.RouteWriter;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Reads OpenAPI annotations from controller types and handler methods into compile-time metadata models.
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
      tags.addAll(readTags(controller, processing));
      operations.addAll(readControllerOperations(controller, processing));
    }

    return new OpenApiMetadata(operations, tags);
  }

  private static List<OpenApiOperationDoc> readControllerOperations(
      final TypeElement controller,
      final Processing processing) {
    final List<OpenApiOperationDoc> operations = new ArrayList<>();
    final String prefix = Mirrors.string(
        controller, RestController.class, OpenApiAnnotationAttributes.VALUE, "");

    for (final ExecutableElement method : RouteWriter.handlerMethods(controller)) {
      readMethodOperation(method, prefix, processing).ifPresent(operations::add);
    }

    return operations;
  }

  private static Optional<OpenApiOperationDoc> readMethodOperation(
      final ExecutableElement method,
      final String prefix,
      final Processing processing) {
    final Optional<MethodMapping> mapping = mappingOf(method);
    if (mapping.isEmpty()) {
      warnIfOpenApiOnUnmapped(method, processing);
      return Optional.empty();
    }

    final String path = PathUtils.join(prefix, mapping.get().path());
    return readOperation(method, mapping.get().httpMethod(), path, processing);
  }

  private static void warnIfOpenApiOnUnmapped(
      final ExecutableElement method,
      final Processing processing) {
    if (Mirrors.of(method, OpenApi.class) != null) {
      Diagnostics.warning(
          processing.messager(),
          method,
          "@OpenApi has no effect on methods without an HTTP mapping annotation");
    }
  }

  private static Optional<OpenApiOperationDoc> readOperation(
      final ExecutableElement method,
      final String httpMethod,
      final String path,
      final Processing processing) {
    final AnnotationMirror openApi = Mirrors.of(method, OpenApi.class);
    if (openApi == null) {
      return Optional.empty();
    }

    final List<AnnotationMirror> entries = AnnotationMirrors.nested(
        Mirrors.member(processing.elements(), openApi, OpenApiAnnotationAttributes.VALUE));
    if (entries.isEmpty()) {
      return Optional.empty();
    }

    final OpenApiOperationDoc doc = new OpenApiOperationDoc(httpMethod, path);
    for (final AnnotationMirror entry : entries) {
      applyOperation(doc, method, entry, processing);
    }
    return Optional.of(doc);
  }

  private static void applyOperation(
      final OpenApiOperationDoc doc,
      final ExecutableElement method,
      final AnnotationMirror operation,
      final Processing processing) {
    applyOperationScalars(doc, operation);

    for (final String tag : AnnotationMirrors.strings(
        Mirrors.member(processing.elements(), operation, OpenApiAnnotationAttributes.TAGS))) {
      doc.tag(tag);
    }
    for (final AnnotationMirror parameter : AnnotationMirrors.nested(
        Mirrors.member(processing.elements(), operation, OpenApiAnnotationAttributes.PARAMETERS))) {
      doc.parameter(readParameter(parameter));
    }
    for (final AnnotationMirror response : AnnotationMirrors.nested(
        Mirrors.member(processing.elements(), operation, OpenApiAnnotationAttributes.RESPONSES))) {
      doc.response(readResponse(response));
    }

    readRequestBody(method, operation, processing).ifPresent(doc::requestBody);
  }

  private static void applyOperationScalars(
      final OpenApiOperationDoc doc,
      final AnnotationMirror operation) {
    final String operationId = Mirrors.string(operation, OpenApiAnnotationAttributes.OPERATION_ID, "");
    if (!operationId.isBlank()) {
      doc.operationId(operationId);
    }

    final String summary = Mirrors.string(operation, OpenApiAnnotationAttributes.SUMMARY, "");
    if (!summary.isBlank()) {
      doc.summary(summary);
    }

    final String description = Mirrors.string(operation, OpenApiAnnotationAttributes.DESCRIPTION, "");
    if (!description.isBlank()) {
      doc.description(description);
    }

    if (Mirrors.bool(operation, OpenApiAnnotationAttributes.DEPRECATED, false)) {
      doc.deprecated(true);
    }

    if (Mirrors.bool(operation, OpenApiAnnotationAttributes.HIDDEN, false)) {
      doc.hidden(true);
    }
  }

  private static OpenApiParameterDoc readParameter(final AnnotationMirror parameter) {
    return new OpenApiParameterDoc(
            Mirrors.string(parameter, OpenApiAnnotationAttributes.NAME, ""),
            Mirrors.string(
                parameter, OpenApiAnnotationAttributes.IN, OpenApiDefaults.DEFAULT_PARAMETER_IN))
        .description(Mirrors.string(parameter, OpenApiAnnotationAttributes.DESCRIPTION, ""))
        .required(Mirrors.bool(parameter, OpenApiAnnotationAttributes.REQUIRED, false))
        .example(Mirrors.string(parameter, OpenApiAnnotationAttributes.EXAMPLE, ""))
        .deprecated(Mirrors.bool(parameter, OpenApiAnnotationAttributes.DEPRECATED, false));
  }

  private static OpenApiResponseDoc readResponse(final AnnotationMirror response) {
    return new OpenApiResponseDoc(Mirrors.string(
            response, OpenApiAnnotationAttributes.CODE, OpenApiDefaults.DEFAULT_RESPONSE_CODE))
        .description(Mirrors.string(response, OpenApiAnnotationAttributes.DESCRIPTION, ""))
        .mediaType(Mirrors.string(
            response, OpenApiAnnotationAttributes.MEDIA_TYPE, OpenApiDefaults.DEFAULT_MEDIA_TYPE))
        .example(Mirrors.string(response, OpenApiAnnotationAttributes.EXAMPLE, ""))
        .exampleName(Mirrors.string(
            response, OpenApiAnnotationAttributes.EXAMPLE_NAME, OpenApiDefaults.DEFAULT_EXAMPLE_NAME));
  }

  private static Optional<OpenApiRequestBodyDoc> readRequestBody(
      final ExecutableElement method,
      final AnnotationMirror operation,
      final Processing processing) {
    final List<AnnotationMirror> requestBodies = AnnotationMirrors.nested(
        Mirrors.member(processing.elements(), operation, OpenApiAnnotationAttributes.REQUEST_BODY));
    if (requestBodies.isEmpty()) {
      return Optional.empty();
    }

    if (requestBodies.size() > 1) {
      Diagnostics.warning(
          processing.messager(),
          method,
          "@OpenApiOperation declares multiple requestBody entries; only the first is used");
    }

    final AnnotationMirror requestBody = requestBodies.getFirst();
    return Optional.of(new OpenApiRequestBodyDoc()
        .description(Mirrors.string(requestBody, OpenApiAnnotationAttributes.DESCRIPTION, ""))
        .required(Mirrors.bool(requestBody, OpenApiAnnotationAttributes.REQUIRED, true))
        .mediaType(Mirrors.string(
            requestBody, OpenApiAnnotationAttributes.MEDIA_TYPE, OpenApiDefaults.DEFAULT_MEDIA_TYPE))
        .example(Mirrors.string(requestBody, OpenApiAnnotationAttributes.EXAMPLE, ""))
        .exampleName(Mirrors.string(
            requestBody, OpenApiAnnotationAttributes.EXAMPLE_NAME, OpenApiDefaults.DEFAULT_EXAMPLE_NAME)));
  }

  private static List<OpenApiTagDoc> readTags(
      final TypeElement controller,
      final Processing processing) {
    final List<OpenApiTagDoc> tags = new ArrayList<>();

    for (final AnnotationMirror tag : AnnotationMirrors.repeated(
        controller, OpenApiTag.class, OpenApiTags.class, processing)) {
      final String name = Mirrors.string(tag, OpenApiAnnotationAttributes.NAME, "");
      if (name.isBlank()) {
        Diagnostics.warning(
            processing.messager(),
            controller,
            "@OpenApiTag requires a non-blank name");
        continue;
      }
      tags.add(new OpenApiTagDoc(name)
          .description(Mirrors.string(tag, OpenApiAnnotationAttributes.DESCRIPTION, "")));
    }

    return tags;
  }

  private static Optional<MethodMapping> mappingOf(final ExecutableElement method) {
    final HttpMapping mapping = Mirrors.meta(method, HttpMapping.class);
    if (mapping == null) {
      return Optional.empty();
    }

    final AnnotationMirror mirror = Mirrors.withMeta(method, HttpMapping.class);
    return Optional.of(new MethodMapping(
        mapping.method(),
        Mirrors.string(mirror, OpenApiAnnotationAttributes.VALUE, "")));
  }
}
