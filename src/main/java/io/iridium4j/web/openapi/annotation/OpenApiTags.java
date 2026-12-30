package io.iridium4j.web.openapi.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Container for repeated {@link OpenApiTag} annotations.
 */
@Target({ ElementType.TYPE, ElementType.ANNOTATION_TYPE })
@Retention(RetentionPolicy.CLASS)
public @interface OpenApiTags {

  /**
   * The repeated tags.
   */
  OpenApiTag[] value();
}
