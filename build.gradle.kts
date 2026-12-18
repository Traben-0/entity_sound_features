
//import gg.essential.gradle.multiversion.StripReferencesTransform.Companion.registerStripReferencesAttribute
import gg.essential.gradle.util.*
//import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    // If you're using Kotlin, it needs to be applied before the multi-version plugin
   // kotlin("jvm")

    // Apply the multi-version plugin, this does all the configuration necessary for the preprocessor to
    // work. In particular it also applies `com.replaymod.preprocess`.
    // In addition it primarily also provides a `platform` extension which you can use in this build script
    // to get the version and mod loader of the current project.
    id("gg.essential.multi-version")
    // If you do not care too much about the details, you can just apply essential-gradle-toolkits' defaults for
    // Minecraft, fabric-loader, forge, mappings, etc. versions.
    // You can also overwrite some of these if need be. See the `gg.essential.defaults.loom` README section.
    // Otherwise you'll need to configure those as usual for (architectury) loom.
    id("gg.essential.defaults")

    id("me.modmuss50.mod-publish-plugin") version "2.0.0-beta.1"
}

//tasks.compileKotlin.setJvmDefault("all")
//tasks.withType<KotlinCompile> {
//    kotlinOptions {
//        languageVersion = "1.9"
//        apiVersion = "1.9"
//    }
//}

repositories {
    mavenCentral()
    // only Modrinth mods come from here, and only from here, so their lookups skip the other repositories
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") }
        filter { includeGroup("maven.modrinth") }
    }
    maven("https://maven.terraformersmc.com/")
}

val mcVersion = platform.mcVersion
val modVersion = properties["mod_version"].toString()

base.archivesName.set("entity_sound_features-$modVersion-${project.name}")


val manuallyAccessTransform = mcVersion >= 26_00_00 && platform.isForgeLike
val accessWidener = "entity_sound_features_" + when {
    mcVersion >= 26_04_00 -> 13
    mcVersion >= 26_01_00 -> 12
    mcVersion >= 12106 -> 11
    mcVersion >= 12105 -> 10
    mcVersion >= 12104 -> 9
    mcVersion >= 12102 -> 8
    mcVersion >= 12100 -> 7
    mcVersion >= 12006 -> 6
    mcVersion >= 12004 -> 5
    mcVersion >= 12001 -> 4
    else -> throw IllegalStateException("Unsupported version: $mcVersion")
} + ".accesswidener"

//val common = registerStripReferencesAttribute("common") {
//    excludes.add("net.minecraft")
//}

dependencies {
    // If you are depending on a multi-version library following the same scheme as the Essential libraries (that is
    // e.g. `elementa-1.8.9-forge`), you can `toString` `platform` directly to get the respective artifact id.
//    api("gg.essential:elementa:710")


    // universalcraft neoforge is just forge currently
//    val ucVer =
//        if(platform.isNeoForge) platform.toString().replace("neo","")
//        else platform.toString()
//
//    compileOnly("gg.essential:universalcraft-$ucVer:415"){
//        // Setting the attribute to `true` will cause the transformer to apply to this specific artifact
//        attributes { attribute(common, true) }
//    }
//    compileOnly("gg.essential:elementa:710"){
//        attributes { attribute(common, true) }
//    }
//    compileOnly("gg.essential:vigilance:306"){
//        attributes { attribute(common, true) }
//        exclude(group = "gg.essential", module = "elementa")
//    }
//
//    implementation(include("gg.essential:elementa:710")!!)
//    implementation(include("gg.essential:universalcraft-$ucVer:415")!!)
//    implementation(include("gg.essential:vigilance:306")!!)


    fun modImpl(modPrefix: String, vararg versions: Pair<Int, String?>): Boolean {
        for ((versionMC, versionMod) in versions) {
            if (platform.mcVersion >= versionMC) {
                if (versionMod != null) {
                    modImplementation("$modPrefix$versionMod") {
                        exclude("net.fabricmc.fabric-api")
                        isTransitive = true
                    }
                    return true
                }
                break
            }
        }
        return false
    }

    fun ver(fabric: String?, forge: String?, neoforge: String?): String? = when {
        platform.isFabric -> fabric
        platform.isForge -> forge
        else -> neoforge
    }

    infix fun String.setVar(enabled: Boolean) = preprocess.vars.put(this, if (enabled) 1 else 0)

    if (properties["use_local_etf_emf"] == "true") {
        // used to run with a local ETF/EMF repo that may have changes, adjust the paths to suit your needs
        val etf = "entity_texture_features-${properties["etf_version"]}-${project.name}"
        modImplementation(files(File(rootDir.parent, "Entity_Texture_Features/jars/$etf.jar")))
        val emf = "entity_model_features-${properties["emf_version"]}-${project.name}"
        modImplementation(files(File(rootDir.parent, "Entity_Model_Features/jars/$emf.jar")))
    } else {
        // public modrinth ETF builds
        val etf = "${properties["etf_version"]}-${platform.loaderStr.lowercase()}-${platform.mcVersionStr}"
        modImplementation("maven.modrinth:entitytexturefeatures:$etf")

        // public modrinth EMF builds
        val emf = "${properties["emf_version"]}-${platform.loaderStr.lowercase()}-${platform.mcVersionStr}"
        modImplementation("maven.modrinth:entity-model-features:$emf")
    }

    if (platform.isFabric) {
        modImpl(
            "maven.modrinth:modmenu:",
            26_03_00 to "xckkBHD5",
            26_01_00 to "XIDyVLo7",
            1_21_05 to "R7uVB42W",
            1_21_02 to "PcJvQYqu",
            1_21_00 to "9FL4cmP7",
            1_20_06 to "mtTzRMV2",
            1_20_04 to "sjtVVlsA",
            1_20_02 to "TwfjidT5",
            1_20_00 to "RTFDnTKf",
        )
    }

    if (platform.isNeoForge && mcVersion < 12002) { // NeoForge 20.2.84+ added it themselves
        include("io.github.llamalad7:mixinextras-neoforge:0.4.1:slim")
    }
    if (platform.isForge) {
        compileOnly(annotationProcessor("io.github.llamalad7:mixinextras-common:0.4.1")!!)
        implementation(include("io.github.llamalad7:mixinextras-forge:0.4.1")!!)
    }

    implementation("com.demonwav.mcdev:annotations:2.1.0")

}

tasks.processResources {
    // Expansions are already set up for `version` (or `file.jarVersion`) and `mcVersionStr`.
    // You do not need to set those up manually.
}

loom {
    // If you need to use a tweaker on legacy (1.12.2 and below) forge:
//    if (platform.isLegacyForge) {
//        launchConfigs.named("client") {
//            arg("--tweakClass", "gg.essential.loader.stage0.EssentialSetupTweaker")
//            // And maybe a core mod?
//            property("fml.coreMods.load", "com.example.asm.CoreMod")
//        }
//    }
//    // Mixin on forge? (for legacy forge you will still need to register a tweaker to set up mixin)



    accessWidenerPath = project.parent!!.file("src/main/resources/$accessWidener")
    if (isForge) {
        forge {
            mixinConfig("entity_sound_features.mixins.json")
            // And maybe an access transformer?
            // Though try to avoid these, cause they are not automatically translated to Fabric's access widener
            //accessTransformer(project.parent!!.file("src/main/resources/entity_model_features.access"))
            convertAccessWideners = true

        }
    }
    if (isNeoForge) {
        neoForge {
        }
    }
}

loom.noServerRunConfigs()

if (!platform.isFabric) {
    // Loom's launch config task uses Task.project while running on Forge and NeoForge, which the configuration cache
    // does not allow. Marked, Gradle runs the dev runs that need it without the configuration cache, rather than
    // failing them. Builds still use it
    tasks.withType<net.fabricmc.loom.task.launch.GenerateDLIConfigTask>().configureEach {
        notCompatibleWithConfigurationCache("Loom's GenerateDLIConfigTask uses Task.project at execution time")
    }
}

if (platform.isUnobfuscated) {
    tasks.jar {
        if (platform.isForge) {
            // architectury loom only adds this during remapJar, which unobfuscated versions skip
            manifest.attributes("MixinConfigs" to "entity_sound_features.mixins.json")
        }
    }
} else {
    tasks.named<net.fabricmc.loom.task.RemapJarTask>("remapJar") {
        injectAccessWidener = true
        if (!platform.isFabric) atAccessWideners.add(accessWidener)
    }
}

tasks.processResources {
    // copied into locals, as the configuration cache cannot store lambdas that use this script's own values
    val version = modVersion
    val aw = accessWidener
    val excludeAw = manuallyAccessTransform
    val isFabric = platform.isFabric
    val isForge = platform.isForge
    val isNeoForge = platform.isNeoForge
    val oldNeoForgeToml = isNeoForge && mcVersion < 12005

    inputs.property("project_version", version)
    inputs.property("access_widener", aw)
    inputs.property("exclude_access_widener", excludeAw)
    inputs.property("loader", platform.loaderStr)
    filesMatching("fabric.mod.json") {
        expand(mapOf(
            "version" to version,
            "access" to aw
        ))
    }
    filesMatching("META-INF/mods.toml") {
        if (isNeoForge || isFabric) {
            exclude()
        } else {
            expand(mapOf("version" to version))
        }
    }
    filesMatching("META-INF/neoforge.mods.toml") {
        if (isFabric || isForge) {
            exclude()
        } else {
            expand(mapOf("version" to version))
            if (oldNeoForgeToml) {
                // NeoForge still uses the old mods.toml name until 1.20.5
                name = "mods.toml"
            }
        }
    }
    filesMatching("entity_sound_features_*.accesswidener") {
        if (this.name != aw || excludeAw) this.exclude()
    }
}

tasks.register<Copy>("buildBulkJars") {
    dependsOn(tasks.build)

    // only this version's jar, so jars of older mod versions left in build/libs are not copied. build/libs is not
    // emptied, as that would make `build` rebuild every jar the next time
    from(
        if (platform.isUnobfuscated) tasks.jar.flatMap { it.archiveFile }
        else tasks.named<net.fabricmc.loom.task.RemapJarTask>("remapJar").flatMap { it.archiveFile }
    )
    into(rootDir.resolve("jars"))
}

private val versionRangeMap: Map<String, Array<String>> = mapOf(
    "26.1"   to arrayOf("26.1", "26.1.1", "26.1.2", "26.2", "26.3"), // ESF doesn't yet need 26.2 specific code
    "1.21.9" to arrayOf("1.21.9", "1.21.10", "1.21.11"),
    "1.21.6" to arrayOf("1.21.6", "1.21.7", "1.21.8"),
    "1.21.3" to arrayOf("1.21.3", "1.21.2"),
    "1.21"   to arrayOf("1.21", "1.21.1"),
    "1.20.1" to arrayOf("1.20.1", "1.20")
)

private val String.versionRange: Array<String>
    get() = versionRangeMap[this] ?: arrayOf(this)

private fun changelog(): String? {
    val lines = rootProject.rootDir.resolve("CHANGELOG.MD").readText(Charsets.UTF_8).lines()
    val sb = StringBuilder()
    var inside = false

    for (rawLine in lines) {
        val line = rawLine.trim()
        if (line.startsWith("[")) {
            if (line == "[$modVersion]") {
                inside = true
                continue
            } else if (inside) {
                // we've reached the next header after the section we wanted
                break
            } else {
                // if first header wasn't the requested one
                break
            }
        }
        if (inside && line.isNotBlank()) {
            sb.append(line).append("\n")
        }
    }

    if (sb.isBlank()) return null

    return sb.toString()
}

publishMods {
    dryRun.set(mcVersion > 26_03_00) //TODO 26.4 release

    val changes = changelog()
    if (changes == null) {
        println("No changelog entry found at top, assuming development build")
        return@publishMods
    }

    // https://modmuss50.github.io/mod-publish-plugin/
    file.set(
        (if (platform.isUnobfuscated) tasks.jar
        else tasks.named<net.fabricmc.loom.task.RemapJarTask>("remapJar"))
            .get().archiveFile
    )
    changelog.set(changes)
    type.set(STABLE)
    val ver = "$modVersion-${platform.loaderStr}-${platform.mcVersionStr}"
    version.set(ver)
    when {
        platform.isFabric -> {
            modLoaders.add("fabric")
            modLoaders.add("quilt")
        }
        platform.isForge -> {
            modLoaders.add("forge")
        }
        platform.isNeoForge -> {
            modLoaders.add("neoforge")
        }
        else -> {
            throw UnsupportedOperationException()
        }
    }

    displayName.set(ver)

    curseforge {
        projectId.set("1060324")
        accessToken.set(providers.environmentVariable("CURSEFORGE_TOKEN"))
        minecraftVersions.addAll(*platform.mcVersionStr.versionRange)
        clientRequired.set(true)
    }
    modrinth {
        projectId.set("IMuO8COj")
        accessToken.set(providers.environmentVariable("MODRINTH_TOKEN"))
        minecraftVersions.addAll(*platform.mcVersionStr.versionRange)
        requires("entitytexturefeatures", "entity-model-features")
    }
}


//region 26.1+ NEO/FORGE ACCESS TRANSFORMER GENERATION

val generateAt by tasks.registering {
    val inputAw = rootDir.resolve("src/main/resources/$accessWidener")
    val outputDir = layout.buildDirectory.dir("generated/at")
    val outFile = outputDir.get().file("META-INF/accesstransformer.cfg").asFile
    inputs.file(inputAw)
    outputs.dir(outputDir)

    // everything the task runs is in here, as the configuration cache cannot store actions that use this script's
    // own functions or values
    doLast {
        // each access widener line, e.g. `accessible method net/minecraft/Foo bar ()V`, as an access transformer line
        val atLines = inputAw.absoluteFile.readLines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("accessWidener") }
            .map { line ->
                val parts = line.split(" ")
                val prefix = when (parts[0]) {
                    "accessible" -> "public"
                    "extendable", "mutable" -> "public-f"
                    else -> error("Unknown access: ${parts[0]}")
                }
                val owner = parts[2].replace('/', '.')
                when (parts[1]) {
                    "class" -> "$prefix $owner"
                    "method" -> "$prefix $owner ${parts[3]}${parts[4]}"
                    "field" -> "$prefix $owner ${parts[3]}"
                    else -> error("Unknown type: ${parts[1]}")
                }
            }

        outFile.parentFile.mkdirs()
        outFile.writeText(atLines.joinToString("\n"))
    }
}

// Added to the processed resources rather than to the main source set's resources, as Loom fails to set up Minecraft
// if it finds an access transformer there while configuring. The jar and the dev runs get it from the processed
// resources either way
if (manuallyAccessTransform) tasks.processResources { from(generateAt) }
//endregion