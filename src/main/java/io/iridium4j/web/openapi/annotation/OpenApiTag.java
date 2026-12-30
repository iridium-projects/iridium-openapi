package io.iridium4j.web.openapi.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Describes a tag used to group operations. Declare it on a controller to add
 * tag documentation to the generated specification.
 */
@Target({ ElementType.TYPE, ElementType.ANNOTATION_TYPE })
@Retention(RetentionPolicy.CLASS)
@Repeatable(OpenApiTags.class)
public @interface OpenApiTag {

  /**
   * Name of the tag.
   */
  String name();

  /**
   * Description of the tag.
   */
  String description() default "";
}
