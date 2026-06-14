plugins {
    java
    jacoco
    checkstyle
    pmd
}

group = "com.stavre"
version = "0.0.1-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

jacoco {
    toolVersion = "0.8.14"
}

checkstyle {
    isIgnoreFailures = false
    maxWarnings = 0
    toolVersion = "13.2.0"
    configFile = file("config/checkstyle/checkstyle.xml")
}

pmd {
    isConsoleOutput = true
    isIgnoreFailures = false
    toolVersion = "7.16.0"
    ruleSets = emptyList<String>()
    ruleSetFiles = files("config/pmd/ruleset.xml")
}

tasks.withType<Test> {
    useJUnitPlatform()
    finalizedBy(tasks.named("jacocoTestReport"))
}

tasks.named<JacocoReport>("jacocoTestReport") {
    dependsOn(tasks.withType<Test>())
    reports {
        xml.required = true
        html.required = true
    }
}

tasks.named<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    dependsOn(tasks.named("jacocoTestReport"))
    violationRules {
        rule {
            limit {
                minimum = "0.7".toBigDecimal()
            }
        }
    }
}

tasks.named("check") {
    dependsOn("pmdTest", "jacocoTestCoverageVerification")
}
