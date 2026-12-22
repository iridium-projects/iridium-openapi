package cc.asylum.iridium.web.openapi.processor;

import cc.asylum.iridium.codegen.Processing;
import cc.asylum.iridium.codegen.model.Mirrors;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.List;

final class AnnotationMirrors {

  private AnnotationMirrors() {
  }

  static List<AnnotationMirror> nested(final Object raw) {
    return unwrapList(raw, AnnotationMirror.class);
  }

  static List<String> strings(final Object raw) {
    return unwrapList(raw, String.class);
  }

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
