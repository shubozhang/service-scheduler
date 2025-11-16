// build.gradle.kts
plugins {
    kotlin("jvm") version "1.9.20"
    kotlin("plugin.spring") version "1.9.20"
    kotlin("plugin.jpa") version "1.9.20"
    groovy
    id("org.springframework.boot") version "3.2.0"
    id("io.spring.dependency-management") version "1.1.4"
    id("org.jlleitschuh.gradle.ktlint") version "12.0.3"
}

group = "service.scheduler"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}
dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8")
    implementation("org.dmfs:lib-recur:0.15.0")
    runtimeOnly("org.postgresql:postgresql")

    // Testing dependencies
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.spockframework:spock-core:2.3-groovy-4.0")
    testImplementation("org.spockframework:spock-spring:2.3-groovy-4.0")
    testImplementation("org.apache.groovy:groovy:4.0.15")
}

// Configure source sets for integration tests
sourceSets {
    create("integratedTest") {
        kotlin {
            srcDir("src/integratedTest/kotlin")
        }
        resources {
            srcDir("src/integratedTest/resources")
        }
        compileClasspath += sourceSets["main"].output + configurations["testRuntimeClasspath"]
        runtimeClasspath += output + compileClasspath
    }
}

// Add integration test dependencies
val integratedTestImplementation by configurations.getting {
    extendsFrom(configurations["testImplementation"])
}

// Create integration test task
val integratedTest =
    task<Test>("integratedTest") {
        description = "Runs integration tests."
        group = "verification"

        testClassesDirs = sourceSets["integratedTest"].output.classesDirs
        classpath = sourceSets["integratedTest"].runtimeClasspath
        shouldRunAfter("test")

        useJUnitPlatform()
    }

tasks.test {
    useJUnitPlatform()
}

kotlin {
    jvmToolchain(17)
}

// ktlint configuration
configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
    version.set("1.0.1")
    android.set(false)
    outputToConsole.set(true)
    ignoreFailures.set(false)
}
