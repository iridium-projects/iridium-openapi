package cc.asylum.iridium.web.openapi.annotation;

import java.lang.annotation.ElementType;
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
  String mediaType() default "application/json";

  /**
   * Example request body. JSON examples are emitted as structured values,
   * anything else is emitted verbatim as a string.
   */
  String example() default "";

  /**
   * Name of the example shown in the documentation.
   */
  String exampleName() default "example";
}
