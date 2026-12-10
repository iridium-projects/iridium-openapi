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

  public OpenApiParameterDoc(final String name, final String in) {
    this.name = name;
    this.in = in;
  }

  public String name() {
    return name;
  }

  public String in() {
    return in;
  }

  public String description() {
    return description;
  }

  public OpenApiParameterDoc description(final String description) {
    this.description = description;
    return this;
  }

  public boolean required() {
    return required;
  }

  public OpenApiParameterDoc required(final boolean required) {
    this.required = required;
    return this;
  }

  public String example() {
    return example;
  }

  public OpenApiParameterDoc example(final String example) {
    this.example = example;
    return this;
  }

  public boolean deprecated() {
    return deprecated;
  }

  public OpenApiParameterDoc deprecated(final boolean deprecated) {
    this.deprecated = deprecated;
    return this;
  }
}
