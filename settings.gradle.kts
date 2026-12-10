import java.util.Properties
import org.gradle.authentication.http.BasicAuthentication

pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

val mapboxEnvProps = Properties().apply {
  val exampleFile = file(".env.example")
  if (exampleFile.exists()) {
    exampleFile.inputStream().use { load(it) }
  }
  val envFile = file(".env")
  if (envFile.exists()) {
    envFile.inputStream().use { load(it) }
  }
}

val mapboxDownloadsToken: String = (
  providers.gradleProperty("MAPBOX_DOWNLOADS_TOKEN").orNull?.takeIf { it.isNotBlank() }
    ?: System.getenv("MAPBOX_DOWNLOADS_TOKEN")?.takeIf { it.isNotBlank() }
    ?: mapboxEnvProps.getProperty("MAPBOX_DOWNLOADS_TOKEN")?.takeIf { it.isNotBlank() }
    ?: ""
  ).trim().removeSurrounding("\"").removeSurrounding("'")

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
    maven {
      url = uri("https://api.mapbox.com/downloads/v2/releases/maven")
      authentication {
        create<BasicAuthentication>("basic")
      }
      credentials {
        username = "mapbox"
        password = mapboxDownloadsToken
      }
    }
  }
}

rootProject.name = "Oryn"

include(":app")
