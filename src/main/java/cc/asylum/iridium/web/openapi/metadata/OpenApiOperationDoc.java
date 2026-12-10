package cc.asylum.iridium.web.openapi.metadata;

import java.util.ArrayList;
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

  public OpenApiOperationDoc(final String method, final String path) {
    this.method = method;
    this.path = path;
  }

  public String method() {
    return method;
  }

  public String path() {
    return path;
  }

  public String operationId() {
    return operationId;
  }

  public OpenApiOperationDoc operationId(final String operationId) {
    this.operationId = operationId;
    return this;
  }

  public String summary() {
    return summary;
  }

  public OpenApiOperationDoc summary(final String summary) {
    this.summary = summary;
    return this;
  }

  public String description() {
    return description;
  }

  public OpenApiOperationDoc description(final String description) {
    this.description = description;
    return this;
  }

  public List<String> tags() {
    return tags;
  }

  public OpenApiOperationDoc tag(final String tag) {
    this.tags.add(tag);
    return this;
  }

  public boolean deprecated() {
    return deprecated;
  }

  public OpenApiOperationDoc deprecated(final boolean deprecated) {
    this.deprecated = deprecated;
    return this;
  }

  public boolean hidden() {
    return hidden;
  }

  public OpenApiOperationDoc hidden(final boolean hidden) {
    this.hidden = hidden;
    return this;
  }

  public List<OpenApiParameterDoc> parameters() {
    return parameters;
  }

  public OpenApiOperationDoc parameter(final OpenApiParameterDoc parameter) {
    this.parameters.add(parameter);
    return this;
  }

  public OpenApiRequestBodyDoc requestBody() {
    return requestBody;
  }

  public OpenApiOperationDoc requestBody(final OpenApiRequestBodyDoc requestBody) {
    this.requestBody = requestBody;
    return this;
  }

  public List<OpenApiResponseDoc> responses() {
    return responses;
  }

  public OpenApiOperationDoc response(final OpenApiResponseDoc response) {
    this.responses.add(response);
    return this;
  }
}
