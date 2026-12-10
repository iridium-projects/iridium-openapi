package cc.asylum.iridium.web.openapi.metadata;

/**
 * Documentation for a tag used to group operations.
 */
public final class OpenApiTagDoc {

  private final String name;
  private String description;

  public OpenApiTagDoc(final String name) {
    this.name = name;
  }

  public String name() {
    return name;
  }

  public String description() {
    return description;
  }

  public OpenApiTagDoc description(final String description) {
    this.description = description;
    return this;
  }
}
