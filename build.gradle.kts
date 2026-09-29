plugins {
    alias(libs.plugins.iridium.conventions)
}

dependencies {
    api(libs.iridium.core)
    api(libs.iridium.web)
    api(libs.iridium.log)
    api(libs.iridium.config)
    compileOnly(libs.iridium.codegen)
    annotationProcessor(libs.iridium.codegen)
    annotationProcessor(libs.iridium.core)
    annotationProcessor(libs.iridium.web)
    annotationProcessor(libs.iridium.config)

    api(libs.swagger.core)
}
