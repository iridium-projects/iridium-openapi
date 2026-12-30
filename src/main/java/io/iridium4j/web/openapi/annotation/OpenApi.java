package io.iridium4j.web.openapi.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Groups the OpenAPI documentation of a controller method into a single
 * annotation. Each entry describes an operation; parameters, responses and the
 * request body are grouped by the operation they belong to.
 */
@Target({ ElementType.METHOD, ElementType.ANNOTATION_TYPE })
@Retention(RetentionPolicy.CLASS)
public @interface OpenApi {

  /**
   * Operations documented for the method. Entries are merged, so a method can be
   * described across multiple entries if that reads better.
   */
  OpenApiOperation[] value();
}
