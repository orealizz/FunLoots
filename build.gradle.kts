plugins { kotlin("jvm") version "2.5.0" }

group = "su.funtime"
version = "1.0.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

kotlin { jvmToolchain(25) }

dependencies {
    compileOnly(files(providers.gradleProperty("funLibraryJar")
        .orElse("../D/Project/aeth_jopa/FunLibrary/target/FunLibrary-1.0-SNAPSHOT.jar")))
    compileOnly("io.papermc.paper:paper-api:26.3.build.273-stable")
    compileOnly(files(providers.gradleProperty("funItemsJar").orElse("../FunItems/build/libs/FunItems-1.0.0.jar")))
}

tasks.processResources {
    filesMatching("plugin.yml") { expand("version" to project.version) }
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
    testImplementation("com.google.code.gson:gson:2.13.2")
}

tasks.test { useJUnitPlatform() }
