package cc.asylum.iridium.web.openapi.annotation;

import cc.asylum.iridium.web.openapi.OpenApiDefaults;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Documents a response returned by a controller method. Used as a member of
 * {@link OpenApi}.
 */
@Target({})
@Retention(RetentionPolicy.CLASS)
public @interface OpenApiResponse {

  /**
   * HTTP status code, for example {@code 200} or {@code 404}.
   */
  String code() default OpenApiDefaults.DEFAULT_RESPONSE_CODE;

  /**
   * Description of the response.
   */
  String description() default "";

  /**
   * Media type of the response body.
   */
  String mediaType() default OpenApiDefaults.DEFAULT_MEDIA_TYPE;

  /**
   * Example response body. JSON examples are emitted as structured values,
   * anything else is emitted verbatim as a string.
   */
  String example() default "";

  /**
   * Name of the example shown in the documentation.
   */
  String exampleName() default OpenApiDefaults.DEFAULT_EXAMPLE_NAME;
}
