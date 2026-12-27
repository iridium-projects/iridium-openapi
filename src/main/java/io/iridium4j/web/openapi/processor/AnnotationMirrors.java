package io.iridium4j.web.openapi.processor;

import io.iridium4j.codegen.Processing;
import io.iridium4j.codegen.model.Mirrors;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.List;

/**
 * Helper utilities for extracting nested annotations, string arrays, and repeatable annotations from {@link AnnotationMirror} instances.
 */
final class AnnotationMirrors {

  private AnnotationMirrors() {
  }

  /**
   * Extracts nested {@link AnnotationMirror} entries from an annotation attribute value.
   *
   * @param raw the raw annotation member value
   * @return the list of nested annotation mirrors, or an empty list if none are present
   */
  static List<AnnotationMirror> nested(final Object raw) {
    return unwrapList(raw, AnnotationMirror.class);
  }

  /**
   * Extracts string entries from an annotation attribute value.
   *
   * @param raw the raw annotation member value
   * @return the list of string values, or an empty list if none are present
   */
  static List<String> strings(final Object raw) {
    return unwrapList(raw, String.class);
  }

  /**
   * Returns all mirrors of a repeatable annotation on the given element, unwrapping its container annotation when present.
   *
   * @param element    the annotated element to inspect
   * @param annotation the repeatable annotation type
   * @param container  the container annotation type holding repeated annotations
   * @param processing the annotation processing context
   * @return the list of matching annotation mirrors in declaration order
   */
  static List<AnnotationMirror> repeated(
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
      found.addAll(nested(Mirrors.member(
          processing.elements(), mirror, OpenApiAnnotationAttributes.VALUE)));
    }

    return found;
  }

  private static <T> List<T> unwrapList(final Object raw, final Class<T> type) {
    if (!(raw instanceof List<?> values)) {
      return List.of();
    }

    final List<T> result = new ArrayList<>(values.size());
    for (final Object item : values) {
      final Object unwrapped = item instanceof AnnotationValue annotationValue
          ? annotationValue.getValue()
          : item;
      if (type.isInstance(unwrapped)) {
        result.add(type.cast(unwrapped));
      }
    }

    return result;
  }
}
