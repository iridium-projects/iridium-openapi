package cc.asylum.iridium.web.openapi.annotation;

import cc.asylum.iridium.web.openapi.OpenApiDefaults;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Documents the request body accepted by a controller method. Used as a member
 * of {@link OpenApi}.
 */
@Target({})
@Retention(RetentionPolicy.CLASS)
public @interface OpenApiRequestBody {

  /**
   * Description of the request body.
   */
  String description() default "";

  /**
   * Whether the request body is required.
   */
  boolean required() default true;

  /**
   * Media type of the request body.
   */
  String mediaType() default OpenApiDefaults.DEFAULT_MEDIA_TYPE;

  /**
   * Example request body. JSON examples are emitted as structured values,
   * anything else is emitted verbatim as a string.
   */
  String example() default "";

  /**
   * Name of the example shown in the documentation.
   */
  String exampleName() default OpenApiDefaults.DEFAULT_EXAMPLE_NAME;
}
