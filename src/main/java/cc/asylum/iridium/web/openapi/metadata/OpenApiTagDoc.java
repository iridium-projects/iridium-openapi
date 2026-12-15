package cc.asylum.iridium.web.openapi.metadata;

/**
 * Documentation for a tag used to group operations.
 */
public final class OpenApiTagDoc {

  private final String name;
  private String description;

  /**
   * Creates documentation for a tag.
   *
   * @param name the tag name
   */
  public OpenApiTagDoc(final String name) {
    this.name = name;
  }

  /**
   * Returns the tag name.
   *
   * @return the tag name
   */
  public String name() {
    return name;
  }

  /**
   * Returns the tag description.
   *
   * @return the description, or {@code null} when unset
   */
  public String description() {
    return description;
  }

  /**
   * Sets the tag description.
   *
   * @param description the description
   * @return this documentation
   */
  public OpenApiTagDoc description(final String description) {
    this.description = description;
    return this;
  }
}
