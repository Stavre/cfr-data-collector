pluginManagement {
    includeBuild("build-logic")
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "CFR-data-aggregator-scheduled"

include("cfr-scheduler")
include("cfr-api-adapter")
