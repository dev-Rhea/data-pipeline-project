plugins {
    id("java")
    id("org.springframework.boot") version "3.2.0"
    id("io.spring.dependency-management") version "1.1.4"
}

group = "com.project.logconsumer"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    // kafka
    implementation("org.springframework.kafka:spring-kafka")

    // JPA
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")

    // PostegreSQL
    runtimeOnly("org.postgresql:postgresql")

    // Lombok
    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")

    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}

tasks.test {
    useJUnitPlatform()
}

tasks.register("prepareKotlinBuildScriptModel"){}