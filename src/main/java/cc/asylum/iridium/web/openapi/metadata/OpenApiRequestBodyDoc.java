package cc.asylum.iridium.web.openapi.metadata;

import cc.asylum.iridium.web.openapi.OpenApiDefaults;

/**
 * Documentation for a request body.
 */
public final class OpenApiRequestBodyDoc {

  private boolean required = true;
  private String description;
  private String mediaType = OpenApiDefaults.DEFAULT_MEDIA_TYPE;
  private String example;
  private String exampleName = OpenApiDefaults.DEFAULT_EXAMPLE_NAME;

  /**
   * Returns the request body description.
   *
   * @return the description, or {@code null} when unset
   */
  public String description() {
    return description;
  }

  /**
   * Sets the request body description.
   *
   * @param description the description
   * @return this documentation
   */
  public OpenApiRequestBodyDoc description(final String description) {
    this.description = description;
    return this;
  }

  /**
   * Returns whether the request body is required.
   *
   * @return {@code true} when required
   */
  public boolean required() {
    return required;
  }

  /**
   * Sets whether the request body is required.
   *
   * @param required whether the request body is required
   * @return this documentation
   */
  public OpenApiRequestBodyDoc required(final boolean required) {
    this.required = required;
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
  public OpenApiRequestBodyDoc mediaType(final String mediaType) {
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
  public OpenApiRequestBodyDoc example(final String example) {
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
  public OpenApiRequestBodyDoc exampleName(final String exampleName) {
    this.exampleName = exampleName;
    return this;
  }
}
