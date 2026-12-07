pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://api.xposed.info/")
        maven("https://maven.pkg.github.com/libxposed/api")
    }
}

rootProject.name = "wechat-xpos"
include(":app")
