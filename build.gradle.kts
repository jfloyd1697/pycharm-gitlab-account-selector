import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType

plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.1.20"
    id("org.jetbrains.intellij.platform") version "2.7.1"
}

group = "gitlab.account.selector"
version = providers.gradleProperty("pluginVersion").get()

repositories {
    mavenCentral()

    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        create(
            IntelliJPlatformType.PyCharmProfessional,
            providers.gradleProperty("platformVersion").get(),
        )
        bundledPlugin("Git4Idea")
    }
}

kotlin {
    jvmToolchain(21)
}

intellijPlatform {
    pluginConfiguration {
        name = providers.gradleProperty("pluginName")
        version = project.version.toString()

        ideaVersion {
            sinceBuild = "252"
            untilBuild = "252.*"
        }

        description = """
            Select and confirm the GitLab identity used by repositories and
            initialized GitLab submodules on a shared workstation.
        """.trimIndent()
    }
}
