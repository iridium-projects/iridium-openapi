package cc.asylum.iridium.web.openapi.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Describes an operation and groups its parameters, responses and request body.
 * Used as a member of {@link OpenApi}.
 */
@Target({})
@Retention(RetentionPolicy.CLASS)
public @interface OpenApiOperation {

  /**
   * Short summary of what the operation does.
   */
  String summary() default "";

  /**
   * Longer description of the operation, rendered as the operation comment.
   */
  String description() default "";

  /**
   * Explicit operation id. Defaults to a value derived from the route.
   */
  String operationId() default "";

  /**
   * Tags used to group the operation in the generated documentation.
   */
  String[] tags() default {};

  /**
   * Marks the operation as deprecated.
   */
  boolean deprecated() default false;

  /**
   * Hides the operation from the generated documentation.
   */
  boolean hidden() default false;

  /**
   * Documentation for the operation parameters.
   */
  OpenApiParameter[] parameters() default {};

  /**
   * Documentation for the operation responses.
   */
  OpenApiResponse[] responses() default {};

  /**
   * Documentation for the request body. At most one request body is used.
   */
  OpenApiRequestBody[] requestBody() default {};
}
