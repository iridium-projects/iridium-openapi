package cc.asylum.iridium.web.openapi.metadata;

/**
 * Documentation for an operation parameter.
 */
public final class OpenApiParameterDoc {

  private final String name;
  private final String in;
  private String description;
  private boolean required;
  private String example;
  private boolean deprecated;

  /**
   * Creates documentation for a parameter.
   *
   * @param name the parameter name
   * @param in the parameter location
   */
  public OpenApiParameterDoc(final String name, final String in) {
    this.name = name;
    this.in = in;
  }

  /**
   * Returns the parameter name.
   *
   * @return the parameter name
   */
  public String name() {
    return name;
  }

  /**
   * Returns the parameter location.
   *
   * @return the location, such as {@code query} or {@code path}
   */
  public String in() {
    return in;
  }

  /**
   * Returns the parameter description.
   *
   * @return the description, or {@code null} when unset
   */
  public String description() {
    return description;
  }

  /**
   * Sets the parameter description.
   *
   * @param description the description
   * @return this documentation
   */
  public OpenApiParameterDoc description(final String description) {
    this.description = description;
    return this;
  }

  /**
   * Returns whether the parameter is required.
   *
   * @return {@code true} when required
   */
  public boolean required() {
    return required;
  }

  /**
   * Sets whether the parameter is required.
   *
   * @param required whether the parameter is required
   * @return this documentation
   */
  public OpenApiParameterDoc required(final boolean required) {
    this.required = required;
    return this;
  }

  /**
   * Returns the example value.
   *
   * @return the example, or {@code null} when unset
   */
  public String example() {
    return example;
  }

  /**
   * Sets the example value.
   *
   * @param example the example value
   * @return this documentation
   */
  public OpenApiParameterDoc example(final String example) {
    this.example = example;
    return this;
  }

  /**
   * Returns whether the parameter is deprecated.
   *
   * @return {@code true} when deprecated
   */
  public boolean deprecated() {
    return deprecated;
  }

  /**
   * Sets whether the parameter is deprecated.
   *
   * @param deprecated whether the parameter is deprecated
   * @return this documentation
   */
  public OpenApiParameterDoc deprecated(final boolean deprecated) {
    this.deprecated = deprecated;
    return this;
  }
}
