plugins {
    id("cfr.spring-conventions")
}

description = "cfr-api-adapter REST API"

dependencies {
    implementation(libs.spring.boot.webmvc)
    implementation(libs.spring.boot.actuator)
    implementation(libs.spring.cloud.openfeign)
    implementation(libs.jsoup)
    implementation(libs.springdoc.openapi.webmvc.ui)
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    testImplementation(libs.spring.boot.webmvc.test)
    testImplementation(libs.spring.boot.test)
    testImplementation(libs.commons.io)
    testImplementation(libs.assertj.core)
    testCompileOnly(libs.lombok)
    testRuntimeOnly(libs.junit.launcher)
    testAnnotationProcessor(libs.lombok)
}

dependencyManagement {
    imports {
        mavenBom(libs.spring.cloud.dependencies.get().toString())
    }
}

