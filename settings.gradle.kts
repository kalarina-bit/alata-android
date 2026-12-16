pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Необязательное зеркало Maven Central (если central отвечает 429):
        // MAVEN_MIRROR=https://maven-central.storage-download.googleapis.com/maven2/ ./gradlew ...
        // В сборке F-Droid переменной нет — используются только google() и mavenCentral().
        System.getenv("MAVEN_MIRROR")?.takeIf { it.isNotBlank() }?.let { maven(it) }
        mavenCentral()
    }
}
rootProject.name = "Nocturna"
include(":app")
