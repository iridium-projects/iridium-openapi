package cc.asylum.iridium.web.openapi.processor;

import cc.asylum.forgery.expr.Expr;
import cc.asylum.forgery.expr.LocalExpr;
import cc.asylum.forgery.stmt.Block;
import cc.asylum.iridium.codegen.Processing;
import cc.asylum.iridium.codegen.Processor;
import cc.asylum.iridium.codegen.ServiceProvider;
import cc.asylum.iridium.codegen.code.Exprs;
import cc.asylum.iridium.codegen.code.Types;
import cc.asylum.iridium.codegen.model.Elements;
import cc.asylum.iridium.codegen.model.Mirrors;
import cc.asylum.iridium.codegen.write.SourceWriter;
import cc.asylum.iridium.core.util.Paths;
import cc.asylum.iridium.web.controller.RestController;
import cc.asylum.iridium.web.controller.mapping.HttpMapping;
import cc.asylum.iridium.web.openapi.annotation.OpenApi;
import cc.asylum.iridium.web.openapi.annotation.OpenApiTag;
import cc.asylum.iridium.web.openapi.annotation.OpenApiTags;
import cc.asylum.iridium.web.openapi.metadata.OpenApiMetadataProvider;
import cc.asylum.iridium.web.openapi.metadata.OpenApiOperationDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiParameterDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiRequestBodyDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiResponseDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiTagDoc;
import cc.asylum.iridium.web.processor.route.MethodMapping;
import cc.asylum.iridium.web.processor.route.RouteWriter;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Generates {@link OpenApiMetadataProvider} implementations from the
 * {@code @OpenApi} annotations of controller methods.
 */
@ServiceProvider
public final class OpenApiProcessor extends Processor {

  private boolean generated;

  /**
   * Returns the annotations whose elements this processor handles.
   *
   * @return the supported annotation types
   */
  @Override
  public Set<String> getSupportedAnnotationTypes() {
    return Set.of(
        RestController.class.getCanonicalName(),
        OpenApi.class.getCanonicalName(),
        OpenApiTag.class.getCanonicalName(),
        OpenApiTags.class.getCanonicalName());
  }

  /**
   * Collects controller documentation and generates the metadata provider.
   *
   * @param processing the processing context
   */
  @Override
  protected void process(final Processing processing) {
    if (generated) {
      return;
    }

    final Set<TypeElement> controllers = new LinkedHashSet<>();
    controllers.addAll(Elements.annotatedTypes(
        processing.round(), RestController.class, ElementKind.CLASS));
    controllers.addAll(Elements.annotatedTypes(
        processing.round(), RestController.class, ElementKind.INTERFACE));

    if (controllers.isEmpty()) {
      return;
    }

    final List<OpenApiOperationDoc> operations = new ArrayList<>();
    final List<OpenApiTagDoc> tags = new ArrayList<>();

    for (final TypeElement controller : controllers) {
      tags.addAll(tags(controller, processing));

      final String prefix = Mirrors.string(controller, RestController.class, "value", "");

      for (final ExecutableElement method : RouteWriter.handlerMethods(controller)) {
        final Optional<MethodMapping> mapping = mapping(method);
        if (mapping.isEmpty()) {
          continue;
        }

        final String path = Paths.normalize(Paths.join(prefix, mapping.get().path()));
        operation(method, mapping.get().httpMethod(), path, processing).ifPresent(operations::add);
      }
    }

    if (operations.isEmpty() && tags.isEmpty()) {
      return;
    }

    generate(processing, controllers, operations, tags);
    generated = true;
  }

  private Optional<OpenApiOperationDoc> operation(
      final ExecutableElement method,
      final String httpMethod,
      final String path,
      final Processing processing) {
    final AnnotationMirror openApi = Mirrors.of(method, OpenApi.class);
    if (openApi == null) {
      return Optional.empty();
    }

    final List<AnnotationMirror> operations = nested(
        Mirrors.member(processing.elements(), openApi, "value"));

    if (operations.isEmpty()) {
      return Optional.empty();
    }

    final OpenApiOperationDoc doc = new OpenApiOperationDoc(httpMethod, path);

    for (final AnnotationMirror operation : operations) {
      apply(doc, operation, processing);
    }

    return Optional.of(doc);
  }

  private void apply(
      final OpenApiOperationDoc doc,
      final AnnotationMirror operation,
      final Processing processing) {
    final String operationId = Mirrors.string(operation, "operationId", "");
    if (!operationId.isBlank()) {
      doc.operationId(operationId);
    }

    final String summary = Mirrors.string(operation, "summary", "");
    if (!summary.isBlank()) {
      doc.summary(summary);
    }

    final String description = Mirrors.string(operation, "description", "");
    if (!description.isBlank()) {
      doc.description(description);
    }

    for (final String tag : strings(Mirrors.member(processing.elements(), operation, "tags"))) {
      doc.tag(tag);
    }

    if (Mirrors.bool(operation, "deprecated", false)) {
      doc.deprecated(true);
    }

    if (Mirrors.bool(operation, "hidden", false)) {
      doc.hidden(true);
    }

    for (final AnnotationMirror parameter : nested(
        Mirrors.member(processing.elements(), operation, "parameters"))) {
      doc.parameter(new OpenApiParameterDoc(
              Mirrors.string(parameter, "name", ""),
              Mirrors.string(parameter, "in", "query"))
          .description(Mirrors.string(parameter, "description", ""))
          .required(Mirrors.bool(parameter, "required", false))
          .example(Mirrors.string(parameter, "example", ""))
          .deprecated(Mirrors.bool(parameter, "deprecated", false)));
    }

    for (final AnnotationMirror response : nested(
        Mirrors.member(processing.elements(), operation, "responses"))) {
      doc.response(new OpenApiResponseDoc(Mirrors.string(response, "code", "200"))
          .description(Mirrors.string(response, "description", ""))
          .mediaType(Mirrors.string(response, "mediaType", "application/json"))
          .example(Mirrors.string(response, "example", ""))
          .exampleName(Mirrors.string(response, "exampleName", "example")));
    }

    final List<AnnotationMirror> requestBodies = nested(
        Mirrors.member(processing.elements(), operation, "requestBody"));
    if (!requestBodies.isEmpty()) {
      final AnnotationMirror requestBody = requestBodies.getFirst();
      doc.requestBody(new OpenApiRequestBodyDoc()
          .description(Mirrors.string(requestBody, "description", ""))
          .required(Mirrors.bool(requestBody, "required", true))
          .mediaType(Mirrors.string(requestBody, "mediaType", "application/json"))
          .example(Mirrors.string(requestBody, "example", ""))
          .exampleName(Mirrors.string(requestBody, "exampleName", "example")));
    }
  }

  private List<OpenApiTagDoc> tags(final TypeElement controller, final Processing processing) {
    final List<OpenApiTagDoc> tags = new ArrayList<>();

    for (final AnnotationMirror tag : repeated(
        controller, OpenApiTag.class, OpenApiTags.class, processing)) {
      final String name = Mirrors.string(tag, "name", "");
      if (name.isBlank()) {
        continue;
      }
      tags.add(new OpenApiTagDoc(name).description(Mirrors.string(tag, "description", "")));
    }

    return tags;
  }

  private void generate(
      final Processing processing,
      final Set<TypeElement> controllers,
      final List<OpenApiOperationDoc> operations,
      final List<OpenApiTagDoc> tags) {
    final List<TypeElement> roots = Elements.rootTypes(
        processing.round(), ElementKind.CLASS, ElementKind.RECORD, ElementKind.INTERFACE);
    final String pkg = Elements.generatedPackage(
        processing.elements(), roots.isEmpty() ? controllers : roots, "openapi");
    final String name = "OpenApiMetadataGenerated";
    final TypeElement[] origins = controllers.toArray(TypeElement[]::new);

    SourceWriter.writeJava(processing.filer(), pkg, name, type -> {
      type.implements_(OpenApiMetadataProvider.class);

      type.method("operations", method -> {
        method.public_().overrides();
        method.returns(Types.parameterized(List.class, Types.of(OpenApiOperationDoc.class)));
        method.body(body -> body.return_(list(operationExpressions(body, operations))));
      });

      if (!tags.isEmpty()) {
        type.method("tags", method -> {
          method.public_().overrides();
          method.returns(Types.parameterized(List.class, Types.of(OpenApiTagDoc.class)));
          method.body(body -> body.return_(list(tags.stream().map(this::tag).toList())));
        });
      }
    }, origins);

    SourceWriter.writeService(
        processing.filer(), OpenApiMetadataProvider.class, pkg + "." + name, origins);
  }

  private List<Expr> operationExpressions(
      final Block body,
      final List<OpenApiOperationDoc> operations) {
    final List<Expr> expressions = new ArrayList<>();

    for (int i = 0; i < operations.size(); i++) {
      final LocalExpr local = body.local(
          "operation" + i, OpenApiOperationDoc.class, operation(operations.get(i)));
      expressions.add(local);
    }

    return expressions;
  }

  private Expr operation(final OpenApiOperationDoc doc) {
    Expr expression = Exprs.new_(OpenApiOperationDoc.class,
        Exprs.lit(doc.method()), Exprs.lit(doc.path()));

    expression = string(expression, "operationId", doc.operationId());
    expression = string(expression, "summary", doc.summary());
    expression = string(expression, "description", doc.description());

    for (final String tag : doc.tags()) {
      expression = expression.invoke("tag", Exprs.lit(tag));
    }

    if (doc.deprecated()) {
      expression = expression.invoke("deprecated", Exprs.lit(true));
    }

    if (doc.hidden()) {
      expression = expression.invoke("hidden", Exprs.lit(true));
    }

    for (final OpenApiParameterDoc parameter : doc.parameters()) {
      expression = expression.invoke("parameter", parameter(parameter));
    }

    if (doc.requestBody() != null) {
      expression = expression.invoke("requestBody", requestBody(doc.requestBody()));
    }

    for (final OpenApiResponseDoc response : doc.responses()) {
      expression = expression.invoke("response", response(response));
    }

    return expression;
  }

  private Expr parameter(final OpenApiParameterDoc doc) {
    Expr expression = Exprs.new_(OpenApiParameterDoc.class,
        Exprs.lit(doc.name()), Exprs.lit(doc.in()));

    expression = string(expression, "description", doc.description());
    expression = string(expression, "example", doc.example());

    if (doc.required()) {
      expression = expression.invoke("required", Exprs.lit(true));
    }

    if (doc.deprecated()) {
      expression = expression.invoke("deprecated", Exprs.lit(true));
    }

    return expression;
  }

  private Expr requestBody(final OpenApiRequestBodyDoc doc) {
    Expr expression = Exprs.new_(OpenApiRequestBodyDoc.class);

    expression = string(expression, "description", doc.description());
    expression = string(expression, "mediaType", doc.mediaType());
    expression = string(expression, "example", doc.example());
    expression = string(expression, "exampleName", doc.exampleName());

    if (!doc.required()) {
      expression = expression.invoke("required", Exprs.lit(false));
    }

    return expression;
  }

  private Expr response(final OpenApiResponseDoc doc) {
    Expr expression = Exprs.new_(OpenApiResponseDoc.class, Exprs.lit(doc.code()));

    expression = string(expression, "description", doc.description());
    expression = string(expression, "mediaType", doc.mediaType());
    expression = string(expression, "example", doc.example());
    expression = string(expression, "exampleName", doc.exampleName());
    return expression;
  }

  private Expr tag(final OpenApiTagDoc doc) {
    return string(Exprs.new_(OpenApiTagDoc.class, Exprs.lit(doc.name())), "description", doc.description());
  }

  private static Expr string(final Expr expression, final String member, final String value) {
    if (value == null || value.isBlank()) {
      return expression;
    }
    return expression.invoke(member, Exprs.lit(value));
  }

  private static Expr list(final List<Expr> expressions) {
    return Exprs.invokeStatic(List.class, "of", expressions);
  }

  private static Optional<MethodMapping> mapping(final ExecutableElement method) {
    final HttpMapping mapping = Mirrors.meta(method, HttpMapping.class);
    if (mapping == null) {
      return Optional.empty();
    }

    final AnnotationMirror mirror = Mirrors.withMeta(method, HttpMapping.class);
    return Optional.of(new MethodMapping(mapping.method(), Mirrors.string(mirror, "value", "")));
  }

  private static List<AnnotationMirror> repeated(
      final Element element,
      final Class<? extends Annotation> annotation,
      final Class<? extends Annotation> container,
      final Processing processing) {
    final String name = annotation.getCanonicalName();
    final String containerName = container.getCanonicalName();
    final List<AnnotationMirror> found = new ArrayList<>();

    for (final AnnotationMirror mirror : element.getAnnotationMirrors()) {
      final String qualified = Mirrors.qualified(mirror);

      if (qualified.equals(name)) {
        found.add(mirror);
        continue;
      }

      if (!qualified.equals(containerName)) {
        continue;
      }

      final Object value = Mirrors.member(processing.elements(), mirror, "value");
      if (!(value instanceof List<?> values)) {
        continue;
      }

      for (final Object item : values) {
        final Object unwrapped = item instanceof AnnotationValue annotationValue
            ? annotationValue.getValue()
            : item;

        if (unwrapped instanceof AnnotationMirror nested) {
          found.add(nested);
        }
      }
    }

    return found;
  }

  private static List<AnnotationMirror> nested(final Object value) {
    if (!(value instanceof List<?> values)) {
      return List.of();
    }

    final List<AnnotationMirror> result = new ArrayList<>();
    for (final Object item : values) {
      final Object unwrapped = item instanceof AnnotationValue annotationValue
          ? annotationValue.getValue()
          : item;

      if (unwrapped instanceof AnnotationMirror nested) {
        result.add(nested);
      }
    }

    return result;
  }

  private static List<String> strings(final Object value) {
    if (!(value instanceof List<?> values)) {
      return List.of();
    }

    final List<String> result = new ArrayList<>();
    for (final Object item : values) {
      final Object unwrapped = item instanceof AnnotationValue annotationValue
          ? annotationValue.getValue()
          : item;

      if (unwrapped instanceof String string) {
        result.add(string);
      }
    }

    return result;
  }
}
