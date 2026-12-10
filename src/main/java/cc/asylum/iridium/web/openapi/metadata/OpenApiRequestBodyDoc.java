package cc.asylum.iridium.web.openapi.metadata;

/**
 * Documentation for a request body.
 */
public final class OpenApiRequestBodyDoc {

  private boolean required = true;
  private String description;
  private String mediaType = "application/json";
  private String example;
  private String exampleName = "example";

  public String description() {
    return description;
  }

  public OpenApiRequestBodyDoc description(final String description) {
    this.description = description;
    return this;
  }

  public boolean required() {
    return required;
  }

  public OpenApiRequestBodyDoc required(final boolean required) {
    this.required = required;
    return this;
  }

  public String mediaType() {
    return mediaType;
  }

  public OpenApiRequestBodyDoc mediaType(final String mediaType) {
    this.mediaType = mediaType;
    return this;
  }

  public String example() {
    return example;
  }

  public OpenApiRequestBodyDoc example(final String example) {
    this.example = example;
    return this;
  }

  public String exampleName() {
    return exampleName;
  }

  public OpenApiRequestBodyDoc exampleName(final String exampleName) {
    this.exampleName = exampleName;
    return this;
  }
}
