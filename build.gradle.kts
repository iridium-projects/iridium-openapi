plugins {
    alias(iridiumLibs.plugins.iridium.extension)
    id("iridium.java")
    id("iridium.publish")
    id("iridium.test")
}

dependencies {
    api(iridiumLibs.swagger.core)
    testImplementation("io.iridium4j:iridium-codegen")
}
