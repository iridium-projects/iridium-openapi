package io.iridium4j.web.openapi.processor;

import io.iridium4j.codegen.Processing;
import io.iridium4j.codegen.Processor;
import io.iridium4j.codegen.test.CompilationResult;
import io.iridium4j.codegen.test.CompilationTester;
import io.iridium4j.codegen.test.SourceFile;
import io.iridium4j.web.openapi.metadata.OpenApiMetadataProvider;
import io.iridium4j.web.openapi.metadata.OpenApiOperationDoc;
import io.iridium4j.web.openapi.metadata.OpenApiParameterDoc;
import io.iridium4j.web.openapi.metadata.OpenApiRequestBodyDoc;
import io.iridium4j.web.openapi.metadata.OpenApiResponseDoc;
import io.iridium4j.web.openapi.metadata.OpenApiTagDoc;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OpenApiProcessorTest {

  @Test
  void generatesMetadataProviderFromAnnotatedController() {
    final SourceFile controller = SourceFile.of("test.app.ItemController", """
        package test.app;

        import io.iridium4j.web.controller.RestController;
        import io.iridium4j.web.controller.mapping.POST;
        import io.iridium4j.web.openapi.annotation.OpenApi;
        import io.iridium4j.web.openapi.annotation.OpenApiOperation;
        import io.iridium4j.web.openapi.annotation.OpenApiParameter;
        import io.iridium4j.web.openapi.annotation.OpenApiRequestBody;
        import io.iridium4j.web.openapi.annotation.OpenApiResponse;
        import io.iridium4j.web.openapi.annotation.OpenApiTag;
        import io.iridium4j.web.response.Response;

        @OpenApiTag(name = "Items", description = "Item endpoints")
        @RestController("/items")
        public final class ItemController {

          @OpenApi({
              @OpenApiOperation(
                  operationId = "createItem",
                  summary = "Create item",
                  description = "Creates a new item.",
                  tags = {"Items"},
                  deprecated = true,
                  parameters = @OpenApiParameter(
                      name = "dryRun",
                      in = "query",
                      description = "Validate only",
                      required = true,
                      example = "true",
                      deprecated = true),
                  requestBody = @OpenApiRequestBody(
                      description = "Item payload",
                      required = false,
                      example = "{\\"name\\":\\"Book\\"}"),
                  responses = {
                      @OpenApiResponse(code = "201", description = "Created"),
                      @OpenApiResponse(code = "400", description = "Bad request", mediaType = "text/plain", example = "bad", exampleName = "err")
                  })
          })
          @POST("/{group}")
          public Response<String> create(final String group) {
            return Response.ok(group);
          }
        }
        """);

    try (CompilationResult result = CompilationTester.compile(new OpenApiProcessor(), controller)) {
      result.assertSucceeded();

      final String generatedCode = result.readGeneratedSourceByName("OpenApiMetadataGenerated");
      assertTrue(generatedCode.contains("author = \"iridium-openapi\""), generatedCode);
      assertFalse(generatedCode.contains("date = \""), generatedCode);
      assertFalse(generatedCode.contains(".mediaType(\"application/json\")"), generatedCode);
      assertFalse(generatedCode.contains(".exampleName(\"example\")"), generatedCode);

      final List<OpenApiMetadataProvider> providers = result.loadServices(OpenApiMetadataProvider.class);
      assertEquals(1, providers.size());
      final OpenApiMetadataProvider provider = providers.getFirst();

      assertEquals(1, provider.tags().size());
      final OpenApiTagDoc tag = provider.tags().getFirst();
      assertEquals("Items", tag.name());
      assertEquals("Item endpoints", tag.description());

      assertEquals(1, provider.operations().size());
      final OpenApiOperationDoc op = provider.operations().getFirst();
      assertEquals("POST", op.method());
      assertEquals("/items/{group}", op.path());
      assertEquals("createItem", op.operationId());
      assertEquals("Create item", op.summary());
      assertEquals("Creates a new item.", op.description());
      assertEquals(List.of("Items"), op.tags());
      assertTrue(op.deprecated());

      assertEquals(1, op.parameters().size());
      final OpenApiParameterDoc param = op.parameters().getFirst();
      assertEquals("dryRun", param.name());
      assertEquals("query", param.in());
      assertEquals("Validate only", param.description());
      assertTrue(param.required());
      assertEquals("true", param.example());
      assertTrue(param.deprecated());

      final OpenApiRequestBodyDoc body = op.requestBody();
      assertNotNull(body);
      assertEquals("Item payload", body.description());
      assertFalse(body.required());
      assertEquals("application/json", body.mediaType());
      assertEquals("example", body.exampleName());

      assertEquals(2, op.responses().size());
      final OpenApiResponseDoc created = op.responses().get(0);
      assertEquals("201", created.code());
      assertEquals("Created", created.description());
      final OpenApiResponseDoc bad = op.responses().get(1);
      assertEquals("400", bad.code());
      assertEquals("text/plain", bad.mediaType());
      assertEquals("bad", bad.example());
      assertEquals("err", bad.exampleName());
    }
  }

  @Test
  void emitsWarningsForBlankTagMultipleRequestBodiesAndUnmappedMethod() {
    final SourceFile controller = SourceFile.of("test.warn.WarningController", """
        package test.warn;

        import io.iridium4j.web.controller.RestController;
        import io.iridium4j.web.controller.mapping.POST;
        import io.iridium4j.web.openapi.annotation.OpenApi;
        import io.iridium4j.web.openapi.annotation.OpenApiOperation;
        import io.iridium4j.web.openapi.annotation.OpenApiRequestBody;
        import io.iridium4j.web.openapi.annotation.OpenApiTag;
        import io.iridium4j.web.response.Response;

        @OpenApiTag(name = " ")
        @RestController("/warn")
        public final class WarningController {

          @OpenApi({@OpenApiOperation(summary = "Ignored")})
          public void unmapped() {
          }

          @OpenApi({
              @OpenApiOperation(
                  requestBody = {
                      @OpenApiRequestBody(description = "First"),
                      @OpenApiRequestBody(description = "Second")
                  })
          })
          @POST("/submit")
          public Response<String> submit() {
            return Response.ok("ok");
          }
        }
        """);

    try (CompilationResult result = CompilationTester.compile(new OpenApiProcessor(), controller)) {
      result.assertSucceeded();
      result.assertWarningContaining("non-blank name");
      result.assertWarningContaining("without an HTTP mapping");
      result.assertWarningContaining("multiple requestBody");
    }
  }

  @Test
  void scopesGeneratedPackageWhenCodegenScopeOptionIsPresent() throws IOException {
    final SourceFile controller = SourceFile.of("test.app.ScopedController", """
        package test.app;

        import io.iridium4j.web.controller.RestController;
        import io.iridium4j.web.controller.mapping.GET;
        import io.iridium4j.web.openapi.annotation.OpenApi;
        import io.iridium4j.web.openapi.annotation.OpenApiOperation;
        import io.iridium4j.web.openapi.annotation.OpenApiTag;
        import io.iridium4j.web.response.Response;

        @OpenApiTag(name = "Scoped", description = "Test scoped tag")
        @RestController("/scoped")
        public final class ScopedController {

          @OpenApi({@OpenApiOperation(operationId = "scopedPing", summary = "Scoped ping", tags = {"Scoped"})})
          @GET("/ping")
          public Response<String> ping() {
            return Response.ok("pong");
          }
        }
        """);

    try (CompilationResult result = CompilationTester.compile(
        List.of(new OpenApiProcessor()),
        List.of("-Airidium.codegen.scope=test"),
        List.of(controller))) {
      result.assertSucceeded();

      final Path generatedSource = result.findGeneratedSource("OpenApiMetadataGenerated").orElseThrow();
      assertTrue(Files.exists(generatedSource), () -> "Expected scoped file at " + generatedSource);
      assertEquals("openapi", generatedSource.getParent().getFileName().toString());
      assertTrue(generatedSource.toString().replace('\\', '/').contains("test/app/gen/test/"), generatedSource.toString());

      final List<OpenApiMetadataProvider> providers = result.loadServices(OpenApiMetadataProvider.class);
      assertEquals(1, providers.size());
      final String providerClassName = providers.getFirst().getClass().getName();
      assertTrue(
          providerClassName.startsWith("test.app.gen.test.")
              && providerClassName.endsWith(".openapi.OpenApiMetadataGenerated"),
          () -> "Unexpected scoped provider class: " + providerClassName);
      assertEquals("scopedPing", providers.getFirst().operations().getFirst().operationId());
    }
  }

  @Test
  void aggregatesMultiRoundAndComposedControllersIntoSingleMetadataProvider() {
    final Processor roundTwoEmitter = new Processor() {
      private boolean emitted;

      @Override
      public Set<String> getSupportedAnnotationTypes() {
        return Set.of("*");
      }

      @Override
      protected void process(final Processing processing) {
        if (this.emitted) {
          return;
        }
        this.emitted = true;
        try (Writer writer = processing.filer().createSourceFile("test.multi.RoundTwoController").openWriter()) {
          writer.write("""
              package test.multi;

              import io.iridium4j.web.controller.RestController;
              import io.iridium4j.web.controller.mapping.GET;
              import io.iridium4j.web.openapi.annotation.OpenApi;
              import io.iridium4j.web.openapi.annotation.OpenApiOperation;
              import io.iridium4j.web.response.Response;

              @RestController("/round2")
              public final class RoundTwoController {
                @OpenApi({@OpenApiOperation(operationId = "roundTwoPing")})
                @GET("/ping")
                public Response<String> ping() {
                  return Response.ok("ok");
                }
              }
              """);
        } catch (final IOException failure) {
          throw new UncheckedIOException(failure);
        }
      }
    };

    try (CompilationResult result = CompilationTester.compile(
        List.of(roundTwoEmitter, new OpenApiProcessor()),
        SourceFile.of("test.multi.DocumentedApi", """
            package test.multi;

            import io.iridium4j.codegen.AliasFor;
            import io.iridium4j.web.controller.RestController;
            import io.iridium4j.web.openapi.annotation.OpenApiTag;
            import java.lang.annotation.ElementType;
            import java.lang.annotation.Retention;
            import java.lang.annotation.RetentionPolicy;
            import java.lang.annotation.Target;

            @RestController
            @OpenApiTag(name = "Composed", description = "Composed tag")
            @Target(ElementType.TYPE)
            @Retention(RetentionPolicy.CLASS)
            public @interface DocumentedApi {
              @AliasFor(annotation = RestController.class, attribute = "value")
              String prefix() default "";
            }
            """),
        SourceFile.of("test.multi.RoundOneController", """
            package test.multi;

            import io.iridium4j.web.controller.mapping.GET;
            import io.iridium4j.web.openapi.annotation.OpenApi;
            import io.iridium4j.web.openapi.annotation.OpenApiOperation;
            import io.iridium4j.web.response.Response;

            @DocumentedApi(prefix = "/round1")
            public final class RoundOneController {
              @OpenApi({@OpenApiOperation(operationId = "roundOnePing", tags = {"Composed"})})
              @GET("/ping")
              public Response<String> ping() {
                return Response.ok("ok");
              }
            }
            """))) {
      result.assertSucceeded();
      final List<OpenApiMetadataProvider> providers = result.loadServices(OpenApiMetadataProvider.class);
      assertEquals(1, providers.size());
      final OpenApiMetadataProvider provider = providers.getFirst();
      assertEquals(1, provider.tags().size());
      assertEquals("Composed", provider.tags().getFirst().name());
      assertEquals(
          List.of("roundOnePing", "roundTwoPing"),
          provider.operations().stream().map(OpenApiOperationDoc::operationId).toList());
    }
  }
}
