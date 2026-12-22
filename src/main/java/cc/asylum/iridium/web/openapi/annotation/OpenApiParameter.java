package cc.asylum.iridium.web.openapi.annotation;

import cc.asylum.iridium.web.openapi.OpenApiDefaults;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Documents an operation parameter. Used as a member of {@link OpenApi}.
 * Parameters already derived from the route (path variables) are merged with
 * the annotated documentation.
 */
@Target({})
@Retention(RetentionPolicy.CLASS)
public @interface OpenApiParameter {

  /**
   * Name of the parameter.
   */
  String name();

  /**
   * Location of the parameter: {@code query}, {@code path}, {@code header} or
   * {@code cookie}.
   */
  String in() default OpenApiDefaults.DEFAULT_PARAMETER_IN;

  /**
   * Description of the parameter.
   */
  String description() default "";

  /**
   * Whether the parameter is required. Path parameters are always required.
   */
  boolean required() default false;

  /**
   * Example value of the parameter.
   */
  String example() default "";

  /**
   * Marks the parameter as deprecated.
   */
  boolean deprecated() default false;
}
