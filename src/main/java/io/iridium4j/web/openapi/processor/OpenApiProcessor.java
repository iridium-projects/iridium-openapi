package io.iridium4j.web.openapi.processor;

import io.iridium4j.codegen.AggregatingProcessor;
import io.iridium4j.codegen.Processing;
import io.iridium4j.codegen.ServiceProvider;
import io.iridium4j.codegen.model.Elements;
import io.iridium4j.codegen.model.MergedAnnotations;
import io.iridium4j.codegen.model.Mirrors;
import io.iridium4j.web.controller.RestController;
import io.iridium4j.web.openapi.metadata.OpenApiMetadataProvider;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.TypeElement;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Aggregating annotation processor that collects {@link RestController} types
 * across all processing rounds and generates a single
 * {@link OpenApiMetadataProvider} implementation from their {@code @OpenApi}
 * and {@code @OpenApiTag} annotations.
 */
@ServiceProvider
public final class OpenApiProcessor extends AggregatingProcessor {

  private final Set<TypeElement> controllers = new LinkedHashSet<>();
  private final Set<TypeElement> roots = new LinkedHashSet<>();

  @Override
  public synchronized void init(final ProcessingEnvironment processingEnv) {
    super.init(processingEnv);
    this.controllers.clear();
    this.roots.clear();
  }

  /**
   * Returns the wildcard annotation pattern so composed {@link RestController},
   * {@code @OpenApi}, and {@code @OpenApiTag} stereotypes as well as
   * controllers generated in later rounds are all discovered.
   *
   * @return a set containing {@code "*"}
   */
  @Override
  public Set<String> getSupportedAnnotationTypes() {
    return Set.of("*");
  }

  @Override
  protected void collect(final Processing processing) {
    for (final TypeElement root : Elements.rootTypes(
        processing.round(), ElementKind.CLASS, ElementKind.RECORD, ElementKind.INTERFACE)) {
      this.roots.add(root);
      this.addOrigin(root);
    }

    for (final TypeElement type : Elements.allTypes(
        processing.round(), ElementKind.CLASS, ElementKind.INTERFACE)) {
      if (MergedAnnotations.from(processing, type).isPresent(RestController.class)
          || Mirrors.of(type, RestController.class) != null) {
        if (this.markProcessed(type)) {
          this.controllers.add(type);
          this.addOrigin(type);
        }
      }
    }
  }

  @Override
  protected void write(final Processing processing) {
    if (this.controllers.isEmpty()) {
      return;
    }

    final Set<TypeElement> sortedControllers = new LinkedHashSet<>();
    this.controllers.stream()
        .sorted(Comparator.comparing(type -> type.getQualifiedName().toString()))
        .forEach(sortedControllers::add);

    final OpenApiMetadata metadata = OpenApiAnnotationReader.read(sortedControllers, processing);
    if (metadata.isEmpty()) {
      return;
    }

    OpenApiMetadataWriter.write(processing, sortedControllers, this.roots, metadata);
  }
}
