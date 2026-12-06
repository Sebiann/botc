import xyz.jpenilla.resourcefactory.bukkit.BukkitPluginYaml

val commitHash = providers.exec {
    commandLine("git", "rev-parse", "--short", "HEAD")
    isIgnoreExitValue = true // no commits yet -> empty output
}.standardOutput.asText.get().trim().ifEmpty { "nogit" }

plugins {
    kotlin("jvm") version libs.versions.kotlin.get()
    kotlin("kapt") version libs.versions.kotlin.get()
    alias(libs.plugins.paperweight.userdev)
    alias(libs.plugins.shadow)
    alias(libs.plugins.run.paper)
    alias(libs.plugins.resource.factory.paper) // Generates paper-plugin.yml based on the Gradle config
}

val minecraftVersion = libs.versions.minecraft.get()

group = "moe.gac"
version = "$minecraftVersion+build-$commitHash"

paperPluginYaml {
    main = "Botc"
    load = BukkitPluginYaml.PluginLoadOrder.STARTUP
    authors.add("Sebiann")
    website = "https://gac.moe/"
    apiVersion = minecraftVersion
}

repositories {
    maven {
        name = "papermc"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }
}

dependencies {
    paperweight.paperDevBundle(libs.versions.paper.api.get())
    implementation(libs.cloud.paper)
    implementation(libs.cloud.annotations)
    implementation(libs.cloud.kotlin.extensions)
    kapt(libs.cloud.annotations)

    implementation(libs.configurate.yaml)
    implementation(libs.configurate.extra.kotlin)

    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        javaParameters = true
    }
}

tasks {
    build {
        dependsOn(shadowJar)
    }

    test {
        useJUnitPlatform()
    }

    runServer {
        minecraftVersion(minecraftVersion)
        jvmArgs("-Xms2G", "-Xmx2G", "-Dcom.mojang.eula.agree=true")
        // ViaVersion + ViaBackwards let the 26.1 test bots in bots/ join; LuckPerms manages permissions.
        downloadPlugins {
            modrinth("viaversion", "5.12.3")
            modrinth("viabackwards", "5.12.3")
            modrinth("luckperms", "v5.5.71-bukkit")
        }
    }

    // Only ship the shaded jar; the plain one lacks dependencies and would crash on the server.
    jar {
        enabled = false
    }

    shadowJar {
        archiveClassifier.set("")
        val shadowPkg = "moe.gac.botc.shade"

        // Paper plugins get their own classloader, so only libraries the Paper server itself ships
        // (configurate + geantyref) need relocating; the server's copy would otherwise be loaded first.
        // Never relocate "kotlin": kotlin-reflect (used by configurate) can't find its built-ins once relocated.
        relocate("org.spongepowered", "${shadowPkg}.org.spongepowered")
        relocate("io.leangen.geantyref", "${shadowPkg}.io.leangen.geantyref")

        // Paper already ships these at runtime.
        dependencies {
            exclude(dependency("org.slf4j:.*"))
            exclude(dependency("org.jetbrains:annotations"))
            exclude(dependency("net.kyori:option"))
        }

        mergeServiceFiles()
    }
}
