pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

rootProject.name = "personal_stock_analyzer"

include(":backend")

// Only include mobile modules when their directories exist (enables lightweight Docker backend builds)
if (file("mobile/shared").exists()) {
    include(":mobile:shared")
}
if (file("mobile/composeApp").exists()) {
    include(":mobile:composeApp")
}
