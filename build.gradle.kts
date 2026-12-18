import build.tasks.ExtractGradleFiles
import build.tasks.PublishArtifactsToLocalBuildRepository

plugins {
    id("build-logic")
}


tasks.withType<ExtractGradleFiles>().configureEach { onlyIf { _ -> true } }
tasks.withType<PublishArtifactsToLocalBuildRepository>().configureEach { onlyIf { _ -> true } }


buildLogic {
    sequenceOf("gradle.version")
        .map(project::findProperty)
        .filterNotNull()
        .map(Any::toString)
        .filterNot(String::isBlank)
        .firstOrNull()
        ?.run { gradleVersion = this }

    license license@{
        this@license.name = "MIT License"
        this@license.url = "https://choosealicense.com/licenses/mit/"
    }

    repository {
        url = "https://maven.pkg.github.com/remal-gradle-api/packages"
        sequenceOf("github.publish-username", "publish-username")
            .map(project::findProperty)
            .filterNotNull()
            .map(Any::toString)
            .filterNot(String::isBlank)
            .firstOrNull()
            ?.run { username = this }
        sequenceOf("github.publish-password", "publish-password")
            .map(project::findProperty)
            .filterNotNull()
            .map(Any::toString)
            .filterNot(String::isBlank)
            .firstOrNull()
            ?.run { password = this }
    }
}


dependencies {
    allConstraints(platform("org.junit:junit-bom:5.14.5"))


    testCompileOnly(gradleTestKit())

    testImplementation("org.junit.jupiter:junit-jupiter-api")
    testImplementation("org.junit.jupiter:junit-jupiter-params")
    testImplementation("com.google.guava:guava:33.7.2-jre")
    testImplementation("org.assertj:assertj-core:3.27.7")

    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}


tasks.withType<Test>().configureEach {
    // Propagate the Maven mirror opt-in to test JVMs, so tests that resolve
    // dependencies use the same mirror as the outer build.
    val mavenMirrorSettingsEnabled = providers.gradleProperty("org.gradle.mirror.maven.settings").map { it.toBoolean() }
        .orElse(System.getProperty("org.gradle.mirror.maven.settings").toBoolean())
        .get()
    if (mavenMirrorSettingsEnabled) {
        systemProperty("org.gradle.mirror.maven.settings", "true")
    }

    useJUnitPlatform()

    val expectedGradleVersion = buildLogic.gradleVersion
    onlyIf { _ ->
        environment("EXPECTED_GRADLE_VERSION", expectedGradleVersion.get())
        return@onlyIf true
    }

    testLogging {
        events("PASSED", "SKIPPED", "FAILED")
    }
}
