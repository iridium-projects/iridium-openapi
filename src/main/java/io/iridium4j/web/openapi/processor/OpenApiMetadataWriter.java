package io.iridium4j.web.openapi.processor;

import io.iridium4j.forgery.expr.Expr;
import io.iridium4j.forgery.expr.LocalExpr;
import io.iridium4j.forgery.stmt.Block;
import io.iridium4j.forgery.type.TypeBuilder;
import io.iridium4j.codegen.Processing;
import io.iridium4j.codegen.code.Exprs;
import io.iridium4j.codegen.code.Types;
import io.iridium4j.codegen.model.Elements;
import io.iridium4j.codegen.write.SourceWriter;
import io.iridium4j.core.util.StringUtils;
import io.iridium4j.web.openapi.OpenApiDefaults;
import io.iridium4j.web.openapi.metadata.OpenApiMetadataProvider;
import io.iridium4j.web.openapi.metadata.OpenApiOperationDoc;
import io.iridium4j.web.openapi.metadata.OpenApiParameterDoc;
import io.iridium4j.web.openapi.metadata.OpenApiRequestBodyDoc;
import io.iridium4j.web.openapi.metadata.OpenApiResponseDoc;
import io.iridium4j.web.openapi.metadata.OpenApiTagDoc;

import javax.lang.model.element.ElementKind;
import javax.lang.model.element.TypeElement;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Generates an {@link OpenApiMetadataProvider} implementation and service descriptor from collected OpenAPI metadata.
 */
final class OpenApiMetadataWriter {

  private OpenApiMetadataWriter() {
  }

  /**
   * Writes the generated {@link OpenApiMetadataProvider} source file and {@code META-INF/services} registration.
   *
   * @param processing  the annotation processing context
   * @param controllers the originating controller type elements
   * @param metadata    the collected OpenAPI metadata to emit
   */
  static void write(
      final Processing processing,
      final Set<TypeElement> controllers,
      final OpenApiMetadata metadata) {
    final List<TypeElement> roots = Elements.rootTypes(
        processing.round(), ElementKind.CLASS, ElementKind.RECORD, ElementKind.INTERFACE);
    final String pkg = Elements.generatedPackage(
        processing,
        roots.isEmpty() ? controllers : roots,
        OpenApiAnnotationAttributes.GENERATED_SUBPACKAGE);
    final String className = OpenApiAnnotationAttributes.GENERATED_CLASS_NAME;
    final TypeElement[] origins = controllers.toArray(TypeElement[]::new);

    SourceWriter.writeJava(processing.filer(), pkg, className, "iridium-openapi", type -> {
      type.implements_(OpenApiMetadataProvider.class);
      emitOperationsMethod(type, metadata.operations());
      emitTagsMethod(type, metadata.tags());
    }, origins);

    SourceWriter.writeService(
        processing.filer(), OpenApiMetadataProvider.class, pkg + "." + className, origins);
  }

  private static void emitOperationsMethod(
      final TypeBuilder<?> type,
      final List<OpenApiOperationDoc> operations) {
    type.method(OpenApiAnnotationAttributes.METHOD_OPERATIONS, method -> {
      method.public_().overrides();
      method.returns(Types.parameterized(List.class, Types.of(OpenApiOperationDoc.class)));
      method.body(body -> body.return_(listOf(operationExpressions(body, operations))));
    });
  }

  private static void emitTagsMethod(
      final TypeBuilder<?> type,
      final List<OpenApiTagDoc> tags) {
    if (tags.isEmpty()) {
      return;
    }

    type.method(OpenApiAnnotationAttributes.METHOD_TAGS, method -> {
      method.public_().overrides();
      method.returns(Types.parameterized(List.class, Types.of(OpenApiTagDoc.class)));
      method.body(body -> body.return_(listOf(tags.stream().map(OpenApiMetadataWriter::emitTag).toList())));
    });
  }

  private static List<Expr> operationExpressions(
      final Block body,
      final List<OpenApiOperationDoc> operations) {
    final List<Expr> expressions = new ArrayList<>(operations.size());

    for (int i = 0; i < operations.size(); i++) {
      final LocalExpr local = body.local(
          OpenApiAnnotationAttributes.OPERATION_LOCAL_PREFIX + i,
          OpenApiOperationDoc.class,
          emitOperation(operations.get(i)));
      expressions.add(local);
    }

    return expressions;
  }

  private static Expr emitOperation(final OpenApiOperationDoc doc) {
    Expr expression = Exprs.new_(
        OpenApiOperationDoc.class, Exprs.lit(doc.method()), Exprs.lit(doc.path()));

    expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.OPERATION_ID, doc.operationId());
    expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.SUMMARY, doc.summary());
    expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.DESCRIPTION, doc.description());

    for (final String tag : doc.tags()) {
      expression = expression.invoke(OpenApiAnnotationAttributes.METHOD_TAG, Exprs.lit(tag));
    }
    if (doc.deprecated()) {
      expression = expression.invoke(OpenApiAnnotationAttributes.DEPRECATED, Exprs.lit(true));
    }
    if (doc.hidden()) {
      expression = expression.invoke(OpenApiAnnotationAttributes.HIDDEN, Exprs.lit(true));
    }
    for (final OpenApiParameterDoc parameter : doc.parameters()) {
      expression = expression.invoke(OpenApiAnnotationAttributes.METHOD_PARAMETER, emitParameter(parameter));
    }
    if (doc.requestBody() != null) {
      expression = expression.invoke(
          OpenApiAnnotationAttributes.REQUEST_BODY, emitRequestBody(doc.requestBody()));
    }
    for (final OpenApiResponseDoc response : doc.responses()) {
      expression = expression.invoke(OpenApiAnnotationAttributes.METHOD_RESPONSE, emitResponse(response));
    }

    return expression;
  }

  private static Expr emitParameter(final OpenApiParameterDoc doc) {
    Expr expression = Exprs.new_(
        OpenApiParameterDoc.class, Exprs.lit(doc.name()), Exprs.lit(doc.in()));

    expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.DESCRIPTION, doc.description());
    expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.EXAMPLE, doc.example());

    if (doc.required()) {
      expression = expression.invoke(OpenApiAnnotationAttributes.REQUIRED, Exprs.lit(true));
    }
    if (doc.deprecated()) {
      expression = expression.invoke(OpenApiAnnotationAttributes.DEPRECATED, Exprs.lit(true));
    }

    return expression;
  }

  private static Expr emitRequestBody(final OpenApiRequestBodyDoc doc) {
    Expr expression = Exprs.new_(OpenApiRequestBodyDoc.class);

    expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.DESCRIPTION, doc.description());
    expression = invokeIfNonDefault(
        expression, OpenApiAnnotationAttributes.MEDIA_TYPE, doc.mediaType(), OpenApiDefaults.DEFAULT_MEDIA_TYPE);
    expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.EXAMPLE, doc.example());
    expression = invokeIfNonDefault(
        expression, OpenApiAnnotationAttributes.EXAMPLE_NAME, doc.exampleName(), OpenApiDefaults.DEFAULT_EXAMPLE_NAME);

    if (!doc.required()) {
      expression = expression.invoke(OpenApiAnnotationAttributes.REQUIRED, Exprs.lit(false));
    }

    return expression;
  }

  private static Expr emitResponse(final OpenApiResponseDoc doc) {
    Expr expression = Exprs.new_(OpenApiResponseDoc.class, Exprs.lit(doc.code()));

    expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.DESCRIPTION, doc.description());
    expression = invokeIfNonDefault(
        expression, OpenApiAnnotationAttributes.MEDIA_TYPE, doc.mediaType(), OpenApiDefaults.DEFAULT_MEDIA_TYPE);
    expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.EXAMPLE, doc.example());
    expression = invokeIfNonDefault(
        expression, OpenApiAnnotationAttributes.EXAMPLE_NAME, doc.exampleName(), OpenApiDefaults.DEFAULT_EXAMPLE_NAME);
    return expression;
  }

  private static Expr emitTag(final OpenApiTagDoc doc) {
    return invokeIfNotBlank(
        Exprs.new_(OpenApiTagDoc.class, Exprs.lit(doc.name())),
        OpenApiAnnotationAttributes.DESCRIPTION,
        doc.description());
  }

  private static Expr invokeIfNotBlank(
      final Expr expression,
      final String member,
      final String value) {
    if (StringUtils.blank(value)) {
      return expression;
    }
    return expression.invoke(member, Exprs.lit(value));
  }

  private static Expr invokeIfNonDefault(
      final Expr expression,
      final String member,
      final String value,
      final String defaultValue) {
    if (StringUtils.blank(value) || defaultValue.equals(value)) {
      return expression;
    }
    return expression.invoke(member, Exprs.lit(value));
  }

  private static Expr listOf(final List<Expr> expressions) {
    return Exprs.invokeStatic(List.class, OpenApiAnnotationAttributes.METHOD_OF, expressions);
  }
}
