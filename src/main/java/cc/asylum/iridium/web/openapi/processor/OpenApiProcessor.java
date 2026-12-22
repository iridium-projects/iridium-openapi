package cc.asylum.iridium.web.openapi.processor;

import cc.asylum.iridium.codegen.Processing;
import cc.asylum.iridium.codegen.Processor;
import cc.asylum.iridium.codegen.ServiceProvider;
import cc.asylum.iridium.codegen.model.Diagnostics;
import cc.asylum.iridium.codegen.model.Elements;
import cc.asylum.iridium.codegen.model.Mirrors;
import cc.asylum.iridium.web.controller.RestController;
import cc.asylum.iridium.web.openapi.annotation.OpenApi;
import cc.asylum.iridium.web.openapi.annotation.OpenApiTag;
import cc.asylum.iridium.web.openapi.annotation.OpenApiTags;
import cc.asylum.iridium.web.openapi.metadata.OpenApiMetadataProvider;
import cc.asylum.iridium.web.processor.route.RouteWriter;

import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import java.util.LinkedHashSet;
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
    final Set<TypeElement> controllers = collectControllers(processing);
    if (controllers.isEmpty()) {
      return;
    }

    if (generated) {
      warnIgnoredControllers(controllers, processing);
      return;
    }

    final OpenApiMetadata metadata = OpenApiAnnotationReader.read(controllers, processing);
    if (metadata.isEmpty()) {
      return;
    }

    OpenApiMetadataWriter.write(processing, controllers, metadata);
    generated = true;
  }

  private static Set<TypeElement> collectControllers(final Processing processing) {
    final Set<TypeElement> controllers = new LinkedHashSet<>();
    controllers.addAll(Elements.annotatedTypes(
        processing.round(), RestController.class, ElementKind.CLASS));
    controllers.addAll(Elements.annotatedTypes(
        processing.round(), RestController.class, ElementKind.INTERFACE));
    return controllers;
  }

  private static void warnIgnoredControllers(
      final Set<TypeElement> controllers,
      final Processing processing) {
    for (final TypeElement controller : controllers) {
      if (hasOpenApiAnnotations(controller)) {
        Diagnostics.warning(
            processing.messager(),
            controller,
            "OpenAPI metadata was already generated in an earlier round; ignoring " + controller.getQualifiedName());
      }
    }
  }

  private static boolean hasOpenApiAnnotations(final TypeElement controller) {
    if (Mirrors.of(controller, OpenApiTag.class) != null
        || Mirrors.of(controller, OpenApiTags.class) != null) {
      return true;
    }

    for (final ExecutableElement method : RouteWriter.handlerMethods(controller)) {
      if (Mirrors.of(method, OpenApi.class) != null) {
        return true;
      }
    }

    return false;
  }
}
