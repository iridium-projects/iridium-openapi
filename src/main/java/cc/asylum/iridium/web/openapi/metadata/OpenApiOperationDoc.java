package cc.asylum.iridium.web.openapi.metadata;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Documentation for a single operation, identified by its HTTP method and path.
 */
public final class OpenApiOperationDoc {

  private final String method;
  private final String path;
  private final List<String> tags = new ArrayList<>();
  private final List<OpenApiParameterDoc> parameters = new ArrayList<>();
  private final List<OpenApiResponseDoc> responses = new ArrayList<>();
  private String operationId;
  private String summary;
  private String description;
  private boolean deprecated;
  private boolean hidden;
  private OpenApiRequestBodyDoc requestBody;

  /**
   * Creates documentation for an operation.
   *
   * @param method the HTTP method
   * @param path the route path
   */
  public OpenApiOperationDoc(final String method, final String path) {
    this.method = method;
    this.path = path;
  }

  /**
   * Returns the HTTP method.
   *
   * @return the HTTP method
   */
  public String method() {
    return method;
  }

  /**
   * Returns the route path.
   *
   * @return the route path
   */
  public String path() {
    return path;
  }

  /**
   * Returns the operation id.
   *
   * @return the operation id, or {@code null} when unset
   */
  public String operationId() {
    return operationId;
  }

  /**
   * Sets the operation id.
   *
   * @param operationId the operation id
   * @return this documentation
   */
  public OpenApiOperationDoc operationId(final String operationId) {
    this.operationId = operationId;
    return this;
  }

  /**
   * Returns the operation summary.
   *
   * @return the summary, or {@code null} when unset
   */
  public String summary() {
    return summary;
  }

  /**
   * Sets the operation summary.
   *
   * @param summary the summary
   * @return this documentation
   */
  public OpenApiOperationDoc summary(final String summary) {
    this.summary = summary;
    return this;
  }

  /**
   * Returns the operation description.
   *
   * @return the description, or {@code null} when unset
   */
  public String description() {
    return description;
  }

  /**
   * Sets the operation description.
   *
   * @param description the description
   * @return this documentation
   */
  public OpenApiOperationDoc description(final String description) {
    this.description = description;
    return this;
  }

  /**
   * Returns the tags of the operation.
   *
   * @return the tags
   */
  public List<String> tags() {
    return Collections.unmodifiableList(tags);
  }

  /**
   * Adds a tag to the operation.
   *
   * @param tag the tag name
   * @return this documentation
   */
  public OpenApiOperationDoc tag(final String tag) {
    this.tags.add(tag);
    return this;
  }

  /**
   * Returns whether the operation is deprecated.
   *
   * @return {@code true} when deprecated
   */
  public boolean deprecated() {
    return deprecated;
  }

  /**
   * Sets whether the operation is deprecated.
   *
   * @param deprecated whether the operation is deprecated
   * @return this documentation
   */
  public OpenApiOperationDoc deprecated(final boolean deprecated) {
    this.deprecated = deprecated;
    return this;
  }

  /**
   * Returns whether the operation is hidden.
   *
   * @return {@code true} when hidden
   */
  public boolean hidden() {
    return hidden;
  }

  /**
   * Sets whether the operation is hidden.
   *
   * @param hidden whether the operation is hidden
   * @return this documentation
   */
  public OpenApiOperationDoc hidden(final boolean hidden) {
    this.hidden = hidden;
    return this;
  }

  /**
   * Returns the documented parameters.
   *
   * @return the parameters
   */
  public List<OpenApiParameterDoc> parameters() {
    return Collections.unmodifiableList(parameters);
  }

  /**
   * Adds a documented parameter.
   *
   * @param parameter the parameter documentation
   * @return this documentation
   */
  public OpenApiOperationDoc parameter(final OpenApiParameterDoc parameter) {
    this.parameters.add(parameter);
    return this;
  }

  /**
   * Returns the documented request body.
   *
   * @return the request body, or {@code null} when unset
   */
  public OpenApiRequestBodyDoc requestBody() {
    return requestBody;
  }

  /**
   * Sets the documented request body.
   *
   * @param requestBody the request body documentation
   * @return this documentation
   */
  public OpenApiOperationDoc requestBody(final OpenApiRequestBodyDoc requestBody) {
    this.requestBody = requestBody;
    return this;
  }

  /**
   * Returns the documented responses.
   *
   * @return the responses
   */
  public List<OpenApiResponseDoc> responses() {
    return Collections.unmodifiableList(responses);
  }

  /**
   * Adds a documented response.
   *
   * @param response the response documentation
   * @return this documentation
   */
  public OpenApiOperationDoc response(final OpenApiResponseDoc response) {
    this.responses.add(response);
    return this;
  }
}
