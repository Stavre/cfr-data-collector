plugins {
    id("cfr.spring-conventions")
}

description = "CFR-data-aggregator scheduled tasks"

dependencies {
    implementation(libs.progressbar)
    implementation(libs.spring.boot.json)
    implementation(libs.spring.cloud.openfeign)
    runtimeOnly(libs.postgresql)
    implementation(libs.spring.boot.data.jpa)
    compileOnly(libs.lombok)
    developmentOnly(libs.spring.boot.devtools)
    annotationProcessor(libs.lombok)
    testImplementation(libs.spring.boot.test)
    testRuntimeOnly(libs.h2)
    testCompileOnly(libs.lombok)
    testRuntimeOnly(libs.junit.launcher)
    testAnnotationProcessor(libs.lombok)
}

dependencyManagement {
    imports {
        mavenBom(libs.spring.cloud.dependencies.get().toString())
    }
}

