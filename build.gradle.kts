import gg.essential.gradle.util.*
import traben.modgradle.*

plugins {
    // Everything that this mod's build shares with my other mods: the preprocessor, Loom, access wideners, resources, unit
    // tests and publishing
    id("traben.mod")
}

repositories {
    mavenCentral()
    modrinth()
    maven("https://maven.terraformersmc.com/")
}

dependencies {

    if (properties["use_local_etf_emf"] == "true") {
        // used to run with a local ETF/EMF repo that may have changes, adjust the paths to suit your needs
        val etf = "entity_texture_features-${properties["etf_version"]}-${project.name}"
        modImplementation(files(File(rootDir.parent, "Entity_Texture_Features/jars/$etf.jar")))
        val emf = "entity_model_features-${properties["emf_version"]}-${project.name}"
        modImplementation(files(File(rootDir.parent, "Entity_Model_Features2/jars/$emf.jar")))
    } else {
        // public modrinth ETF builds
        val etf = "${properties["etf_version"]}-${platform.loaderStr.lowercase()}-${platform.mcVersionStr}"
        modImplementation("maven.modrinth:entitytexturefeatures:$etf")

        // public modrinth EMF builds
        val emf = "${properties["emf_version"]}-${platform.loaderStr.lowercase()}-${platform.mcVersionStr}"
        modImplementation("maven.modrinth:entity-model-features:$emf")
    }

    if (platform.isFabric) {
        modCompile(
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

    mixinExtras()

    implementation("com.demonwav.mcdev:annotations:2.1.0")

}

loom.noServerRunConfigs()

// for specific version releases
publishMods {
    dryRun.set(platform.mcVersion < 26_04_00)
}
