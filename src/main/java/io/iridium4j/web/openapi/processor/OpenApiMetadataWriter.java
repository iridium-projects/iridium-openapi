package io.iridium4j.web.openapi.processor;

import io.iridium4j.codegen.Processing;
import io.iridium4j.codegen.code.Exprs;
import io.iridium4j.codegen.code.Literals;
import io.iridium4j.codegen.code.Reifiable;
import io.iridium4j.codegen.code.Types;
import io.iridium4j.codegen.model.Elements;
import io.iridium4j.codegen.write.SourceWriter;
import io.iridium4j.core.util.StringUtils;
import io.iridium4j.forgery.expr.Expr;
import io.iridium4j.forgery.expr.LocalExpr;
import io.iridium4j.forgery.stmt.Block;
import io.iridium4j.forgery.type.TypeBuilder;
import io.iridium4j.web.openapi.OpenApiDefaults;
import io.iridium4j.web.openapi.metadata.OpenApiMetadataProvider;
import io.iridium4j.web.openapi.metadata.OpenApiOperationDoc;
import io.iridium4j.web.openapi.metadata.OpenApiParameterDoc;
import io.iridium4j.web.openapi.metadata.OpenApiRequestBodyDoc;
import io.iridium4j.web.openapi.metadata.OpenApiResponseDoc;
import io.iridium4j.web.openapi.metadata.OpenApiTagDoc;

import javax.lang.model.element.TypeElement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * Generates an {@link OpenApiMetadataProvider} implementation and service
 * descriptor from collected OpenAPI metadata using {@link Reifiable} and
 * {@link Literals#reify(Object)}.
 */
final class OpenApiMetadataWriter {

  private OpenApiMetadataWriter() {
  }

  /**
   * Writes the generated {@link OpenApiMetadataProvider} source file and
   * {@code META-INF/services} registration.
   *
   * @param processing  the annotation processing context
   * @param controllers the originating controller type elements
   * @param roots       all root types seen across rounds
   * @param metadata    the collected OpenAPI metadata to emit
   */
  static void write(
      final Processing processing,
      final Set<TypeElement> controllers,
      final Collection<TypeElement> roots,
      final OpenApiMetadata metadata) {
    final String pkg = Elements.generatedPackage(
        processing,
        roots.isEmpty() ? controllers : roots,
        OpenApiAnnotationAttributes.GENERATED_SUBPACKAGE);
    final String className = OpenApiAnnotationAttributes.GENERATED_CLASS_NAME;
    final TypeElement[] origins = controllers.toArray(TypeElement[]::new);

    SourceWriter.writeJava(processing, pkg, className, "iridium-openapi", type -> {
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
      final List<ReifiableTag> reifiableTags = tags.stream().map(ReifiableTag::new).toList();
      method.body(body -> body.return_(Literals.reify(reifiableTags)));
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
          Literals.reify(new ReifiableOperation(operations.get(i))));
      expressions.add(local);
    }

    return expressions;
  }

  private static Expr invokeIfNotBlank(
      final Expr expression,
      final String member,
      final String value) {
    if (StringUtils.blank(value)) {
      return expression;
    }
    return expression.invoke(member, Literals.reify(value));
  }

  private static Expr invokeIfNonDefault(
      final Expr expression,
      final String member,
      final String value,
      final String defaultValue) {
    if (StringUtils.blank(value) || defaultValue.equals(value)) {
      return expression;
    }
    return expression.invoke(member, Literals.reify(value));
  }

  private static Expr listOf(final List<Expr> expressions) {
    return Exprs.invokeStatic(List.class, OpenApiAnnotationAttributes.METHOD_OF, expressions);
  }

  private record ReifiableOperation(OpenApiOperationDoc doc) implements Reifiable {

    @Override
    public Expr toExpr() {
      Expr expression = Exprs.new_(
          OpenApiOperationDoc.class, Literals.reify(this.doc.method()), Literals.reify(this.doc.path()));

      expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.OPERATION_ID, this.doc.operationId());
      expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.SUMMARY, this.doc.summary());
      expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.DESCRIPTION, this.doc.description());

      for (final String tag : this.doc.tags()) {
        expression = expression.invoke(OpenApiAnnotationAttributes.METHOD_TAG, Literals.reify(tag));
      }
      if (this.doc.deprecated()) {
        expression = expression.invoke(OpenApiAnnotationAttributes.DEPRECATED, Literals.reify(true));
      }
      if (this.doc.hidden()) {
        expression = expression.invoke(OpenApiAnnotationAttributes.HIDDEN, Literals.reify(true));
      }
      for (final OpenApiParameterDoc parameter : this.doc.parameters()) {
        expression = expression.invoke(
            OpenApiAnnotationAttributes.METHOD_PARAMETER,
            Literals.reify(new ReifiableParameter(parameter)));
      }
      if (this.doc.requestBody() != null) {
        expression = expression.invoke(
            OpenApiAnnotationAttributes.REQUEST_BODY,
            Literals.reify(new ReifiableRequestBody(this.doc.requestBody())));
      }
      for (final OpenApiResponseDoc response : this.doc.responses()) {
        expression = expression.invoke(
            OpenApiAnnotationAttributes.METHOD_RESPONSE,
            Literals.reify(new ReifiableResponse(response)));
      }

      return expression;
    }
  }

  private record ReifiableParameter(OpenApiParameterDoc doc) implements Reifiable {

    @Override
    public Expr toExpr() {
      Expr expression = Exprs.new_(
          OpenApiParameterDoc.class, Literals.reify(this.doc.name()), Literals.reify(this.doc.in()));

      expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.DESCRIPTION, this.doc.description());
      expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.EXAMPLE, this.doc.example());

      if (this.doc.required()) {
        expression = expression.invoke(OpenApiAnnotationAttributes.REQUIRED, Literals.reify(true));
      }
      if (this.doc.deprecated()) {
        expression = expression.invoke(OpenApiAnnotationAttributes.DEPRECATED, Literals.reify(true));
      }

      return expression;
    }
  }

  private record ReifiableRequestBody(OpenApiRequestBodyDoc doc) implements Reifiable {

    @Override
    public Expr toExpr() {
      Expr expression = Exprs.new_(OpenApiRequestBodyDoc.class);

      expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.DESCRIPTION, this.doc.description());
      expression = invokeIfNonDefault(
          expression, OpenApiAnnotationAttributes.MEDIA_TYPE, this.doc.mediaType(), OpenApiDefaults.DEFAULT_MEDIA_TYPE);
      expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.EXAMPLE, this.doc.example());
      expression = invokeIfNonDefault(
          expression, OpenApiAnnotationAttributes.EXAMPLE_NAME, this.doc.exampleName(), OpenApiDefaults.DEFAULT_EXAMPLE_NAME);

      if (!this.doc.required()) {
        expression = expression.invoke(OpenApiAnnotationAttributes.REQUIRED, Literals.reify(false));
      }

      return expression;
    }
  }

  private record ReifiableResponse(OpenApiResponseDoc doc) implements Reifiable {

    @Override
    public Expr toExpr() {
      Expr expression = Exprs.new_(OpenApiResponseDoc.class, Literals.reify(this.doc.code()));

      expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.DESCRIPTION, this.doc.description());
      expression = invokeIfNonDefault(
          expression, OpenApiAnnotationAttributes.MEDIA_TYPE, this.doc.mediaType(), OpenApiDefaults.DEFAULT_MEDIA_TYPE);
      expression = invokeIfNotBlank(expression, OpenApiAnnotationAttributes.EXAMPLE, this.doc.example());
      expression = invokeIfNonDefault(
          expression, OpenApiAnnotationAttributes.EXAMPLE_NAME, this.doc.exampleName(), OpenApiDefaults.DEFAULT_EXAMPLE_NAME);
      return expression;
    }
  }

  private record ReifiableTag(OpenApiTagDoc doc) implements Reifiable {

    @Override
    public Expr toExpr() {
      return invokeIfNotBlank(
          Exprs.new_(OpenApiTagDoc.class, Literals.reify(this.doc.name())),
          OpenApiAnnotationAttributes.DESCRIPTION,
          this.doc.description());
    }
  }
}
