package cc.asylum.iridium.web.openapi.metadata;

/**
 * Documentation for a response.
 */
public final class OpenApiResponseDoc {

  private final String code;
  private String description;
  private String mediaType = "application/json";
  private String example;
  private String exampleName = "example";

  public OpenApiResponseDoc(final String code) {
    this.code = code;
  }

  public String code() {
    return code;
  }

  public String description() {
    return description;
  }

  public OpenApiResponseDoc description(final String description) {
    this.description = description;
    return this;
  }

  public String mediaType() {
    return mediaType;
  }

  public OpenApiResponseDoc mediaType(final String mediaType) {
    this.mediaType = mediaType;
    return this;
  }

  public String example() {
    return example;
  }

  public OpenApiResponseDoc example(final String example) {
    this.example = example;
    return this;
  }

  public String exampleName() {
    return exampleName;
  }

  public OpenApiResponseDoc exampleName(final String exampleName) {
    this.exampleName = exampleName;
    return this;
  }
}
