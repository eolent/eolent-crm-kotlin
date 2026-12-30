pluginManagement { includeBuild("build-logic") }

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
        // The nightly build against the kernel's main: the kernel built from a checkout, published to a folder
        // (-Peolent.repository=<folder>); only a project that names the folder looks there.
        providers.gradleProperty("eolent.repository").orNull?.let { maven { url = uri(it) } }
    }
}

rootProject.name = "eolent-crm-kotlin"

include(":crm:eolent-crm-domain")
include(":crm:eolent-crm-contracts")
include(":crm:eolent-crm-application")
include(":crm:eolent-crm-infrastructure")
include(":crm:eolent-crm-api")
include(":crm:eolent-crm")
