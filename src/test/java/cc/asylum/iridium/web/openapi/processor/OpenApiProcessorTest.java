package cc.asylum.iridium.web.openapi.processor;

import cc.asylum.iridium.web.openapi.metadata.OpenApiMetadataProvider;
import cc.asylum.iridium.web.openapi.metadata.OpenApiOperationDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiParameterDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiRequestBodyDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiResponseDoc;
import cc.asylum.iridium.web.openapi.metadata.OpenApiTagDoc;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.ServiceLoader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OpenApiProcessorTest {

  @TempDir
  Path tempDir;

  @Test
  void generatesMetadataProviderFromAnnotatedController() throws Exception {
    final String source = """
        package test.app;

        import cc.asylum.iridium.web.controller.RestController;
        import cc.asylum.iridium.web.controller.mapping.POST;
        import cc.asylum.iridium.web.openapi.annotation.OpenApi;
        import cc.asylum.iridium.web.openapi.annotation.OpenApiOperation;
        import cc.asylum.iridium.web.openapi.annotation.OpenApiParameter;
        import cc.asylum.iridium.web.openapi.annotation.OpenApiRequestBody;
        import cc.asylum.iridium.web.openapi.annotation.OpenApiResponse;
        import cc.asylum.iridium.web.openapi.annotation.OpenApiTag;
        import cc.asylum.iridium.web.response.Response;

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
        """;

    final CompileResult result = compile("test/app/ItemController.java", source);
    assertTrue(result.succeeded(), () -> "Compilation failed:\n" + result.messages());

    final Path generatedSource = Files.walk(result.generatedDir())
        .filter(path -> path.getFileName().toString().equals("OpenApiMetadataGenerated.java"))
        .findFirst()
        .orElseThrow();
    final String generatedCode = Files.readString(generatedSource, StandardCharsets.UTF_8);
    assertTrue(generatedCode.contains("author = \"iridium-openapi\""));
    assertTrue(generatedCode.contains("date = \""));
    assertFalse(generatedCode.contains(".mediaType(\"application/json\")"));
    assertFalse(generatedCode.contains(".exampleName(\"example\")"));

    try (URLClassLoader loader = new URLClassLoader(
        new URL[] {result.outputDir().toUri().toURL()},
        OpenApiMetadataProvider.class.getClassLoader())) {
      final List<OpenApiMetadataProvider> providers = ServiceLoader.load(OpenApiMetadataProvider.class, loader)
          .stream()
          .map(ServiceLoader.Provider::get)
          .toList();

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
  void emitsWarningsForBlankTagMultipleRequestBodiesAndUnmappedMethod() throws Exception {
    final String source = """
        package test.warn;

        import cc.asylum.iridium.web.controller.RestController;
        import cc.asylum.iridium.web.controller.mapping.POST;
        import cc.asylum.iridium.web.openapi.annotation.OpenApi;
        import cc.asylum.iridium.web.openapi.annotation.OpenApiOperation;
        import cc.asylum.iridium.web.openapi.annotation.OpenApiRequestBody;
        import cc.asylum.iridium.web.openapi.annotation.OpenApiTag;
        import cc.asylum.iridium.web.response.Response;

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
        """;

    final CompileResult result = compile("test/warn/WarningController.java", source);
    assertTrue(result.succeeded(), () -> "Compilation failed:\n" + result.messages());

    final String warnings = result.warningMessages();
    assertTrue(warnings.contains("non-blank name"), () -> "Missing blank tag warning:\n" + warnings);
    assertTrue(warnings.contains("without an HTTP mapping"), () -> "Missing unmapped warning:\n" + warnings);
    assertTrue(warnings.contains("multiple requestBody"), () -> "Missing multiple requestBody warning:\n" + warnings);
  }

  private CompileResult compile(final String relativePath, final String source) throws IOException {
    final Path srcDir = tempDir.resolve("src");
    final Path outDir = tempDir.resolve("out");
    final Path genDir = tempDir.resolve("gen");
    Files.createDirectories(outDir);
    Files.createDirectories(genDir);

    final Path sourceFile = srcDir.resolve(relativePath);
    Files.createDirectories(sourceFile.getParent());
    Files.writeString(sourceFile, source, StandardCharsets.UTF_8);

    final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    final DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();

    try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
      final Iterable<? extends JavaFileObject> units = fileManager.getJavaFileObjectsFromPaths(List.of(sourceFile));
      final List<String> options = List.of(
          "-d", outDir.toString(),
          "-s", genDir.toString(),
          "-classpath", System.getProperty("java.class.path"));

      final JavaCompiler.CompilationTask task = compiler.getTask(null, fileManager, diagnostics, options, null, units);
      task.setProcessors(List.of(new OpenApiProcessor()));
      return new CompileResult(task.call(), outDir, genDir, diagnostics.getDiagnostics());
    }
  }

  private record CompileResult(
      boolean succeeded,
      Path outputDir,
      Path generatedDir,
      List<Diagnostic<? extends JavaFileObject>> diagnostics) {

    String messages() {
      return diagnostics.stream()
          .map(d -> d.getKind() + ": " + d.getMessage(Locale.ROOT))
          .reduce("", (a, b) -> a + b + "\n");
    }

    String warningMessages() {
      return diagnostics.stream()
          .filter(d -> d.getKind() == Diagnostic.Kind.WARNING)
          .map(d -> d.getMessage(Locale.ROOT))
          .reduce("", (a, b) -> a + b + "\n");
    }
  }
}
