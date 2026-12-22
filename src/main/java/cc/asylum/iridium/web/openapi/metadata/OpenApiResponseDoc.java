package cc.asylum.iridium.web.openapi.metadata;

import cc.asylum.iridium.web.openapi.OpenApiDefaults;

/**
 * Documentation for a response.
 */
public final class OpenApiResponseDoc {

  private final String code;
  private String description;
  private String mediaType = OpenApiDefaults.DEFAULT_MEDIA_TYPE;
  private String example;
  private String exampleName = OpenApiDefaults.DEFAULT_EXAMPLE_NAME;

  /**
   * Creates documentation for a response.
   *
   * @param code the HTTP status code
   */
  public OpenApiResponseDoc(final String code) {
    this.code = code;
  }

  /**
   * Returns the HTTP status code.
   *
   * @return the status code
   */
  public String code() {
    return code;
  }

  /**
   * Returns the response description.
   *
   * @return the description, or {@code null} when unset
   */
  public String description() {
    return description;
  }

  /**
   * Sets the response description.
   *
   * @param description the description
   * @return this documentation
   */
  public OpenApiResponseDoc description(final String description) {
    this.description = description;
    return this;
  }

  /**
   * Returns the media type.
   *
   * @return the media type
   */
  public String mediaType() {
    return mediaType;
  }

  /**
   * Sets the media type.
   *
   * @param mediaType the media type
   * @return this documentation
   */
  public OpenApiResponseDoc mediaType(final String mediaType) {
    this.mediaType = mediaType;
    return this;
  }

  /**
   * Returns the example body.
   *
   * @return the example, or {@code null} when unset
   */
  public String example() {
    return example;
  }

  /**
   * Sets the example body.
   *
   * @param example the example value
   * @return this documentation
   */
  public OpenApiResponseDoc example(final String example) {
    this.example = example;
    return this;
  }

  /**
   * Returns the example name.
   *
   * @return the example name
   */
  public String exampleName() {
    return exampleName;
  }

  /**
   * Sets the example name.
   *
   * @param exampleName the example name
   * @return this documentation
   */
  public OpenApiResponseDoc exampleName(final String exampleName) {
    this.exampleName = exampleName;
    return this;
  }
}
