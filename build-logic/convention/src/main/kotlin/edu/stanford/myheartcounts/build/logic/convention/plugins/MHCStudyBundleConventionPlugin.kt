//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.build.logic.convention.plugins

import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.BuildConfigField
import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.gradle.process.ExecOperations
import java.io.File
import java.nio.file.Files
import javax.inject.Inject

/**
 * Packages the study bundles exported from the `MyHeartCounts-StudyDefinitions` submodule as application assets.
 *
 * One bundle is exported per study variant named in [BUNDLE_NAMES_PROPERTY], and each archive's path
 * is exposed as a `STUDY_BUNDLE_ASSET_PATH_<VARIANT>` build config field. Registers an
 * [MHCExportStudyBundle] per application variant, wired into that variant's asset sources, plus an
 * aggregate `exportStudyBundle` task for refreshing the assets before development.
 */
class MHCStudyBundleConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) = with(target) {
        val bundleNames = bundleNames()

        // Applied independently of where this sits among the module's plugins.
        pluginManager.withPlugin(ANDROID_APPLICATION_PLUGIN) {
            tasks.register("exportStudyBundle") {
                group = BUILD_SETUP_GROUP
                description = "Exports the study bundles into the assets of every application variant."
                dependsOn(tasks.withType<MHCExportStudyBundle>())
            }

            extensions.configure<ApplicationAndroidComponentsExtension> {
                onVariants { variant ->
                    val export = tasks.register<MHCExportStudyBundle>(
                        "export${variant.name.replaceFirstChar(Char::titlecase)}StudyBundle"
                    ) {
                        group = BUILD_SETUP_GROUP
                        description = "Exports the study bundles into the ${variant.name} assets."
                        applyStudyBundleConventions(this@with)
                        scratchDirectory.set(layout.buildDirectory.dir("studyBundle/${variant.name}"))
                    }
                    variant.sources.assets?.addGeneratedSourceDirectory(
                        export,
                        MHCExportStudyBundle::outputDirectory
                    )
                    bundleNames.forEach { (studyVariant, archiveName) ->
                        variant.buildConfigFields?.put(
                            "${ASSET_PATH_FIELD_PREFIX}${studyVariant.uppercase()}",
                            provider { BuildConfigField("String", "\"$archiveName\"", "$ASSET_PATH_DOC ($studyVariant)") }
                        )
                    }
                }
            }

            // Unit tests do not package assets, so they read the exported archive from the build
            // directory and have to wait for it.
            tasks.withType<Test>().configureEach {
                dependsOn(tasks.withType<MHCExportStudyBundle>())
            }
        }
    }

    private companion object {
        const val ANDROID_APPLICATION_PLUGIN = "com.android.application"
        const val ASSET_PATH_FIELD_PREFIX = "STUDY_BUNDLE_ASSET_PATH_"
        const val ASSET_PATH_DOC = "Path of the study variant's bundle archive within the app's assets."
    }
}

internal const val BUILD_SETUP_GROUP = "build setup"
internal const val BUNDLE_NAMES_PROPERTY = "myHeartCounts.studyBundle.names"
internal const val PACKAGE_PATH_PROPERTY = "myHeartCounts.studyBundle.packagePath"
internal const val SWIFT_IMAGE_PROPERTY = "myHeartCounts.studyBundle.swiftImage"
internal const val TOOLCHAIN_DEFAULT_PROPERTY = "myHeartCounts.studyBundle.toolchain"
internal const val TOOLCHAIN_PROPERTY = "studyBundleToolchain"

internal fun Project.gradleProperty(name: String): String =
    requireNotNull(providers.gradleProperty(name).orNull) { "Missing gradle property: $name" }

/**
 * The archive each study variant's bundle is exported to, keyed by the exporter's variant name, from
 * a `variant:archive` list separated by commas.
 */
internal fun Project.bundleNames(): Map<String, String> =
    gradleProperty(BUNDLE_NAMES_PROPERTY)
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .associate { entry ->
            val (studyVariant, archiveName) = entry.split(':', limit = 2).also {
                require(it.size == 2 && it.all(String::isNotBlank)) {
                    "Malformed entry '$entry' in $BUNDLE_NAMES_PROPERTY, expected 'variant:archive'"
                }
            }
            studyVariant.trim() to archiveName.trim()
        }
        .also { require(it.isNotEmpty()) { "$BUNDLE_NAMES_PROPERTY names no study variant" } }

/**
 * Configures an export task from the study bundle gradle properties, leaving the scratch and
 * output locations to the registration site.
 */
internal fun MHCExportStudyBundle.applyStudyBundleConventions(project: Project) {
    val packageDirectory = project.rootProject.layout.projectDirectory.dir(project.gradleProperty(PACKAGE_PATH_PROPERTY))
    bundleNames.set(project.bundleNames())
    this.packageDirectory.set(packageDirectory)
    rootDirectory.set(project.rootProject.layout.projectDirectory)
    exporterSources.from(
        packageDirectory.file("Package.swift"),
        // Pins the dependency graph, so a Grove bump re-runs the export even when the
        // submodule's own sources are untouched.
        packageDirectory.file("Package.resolved"),
        packageDirectory.dir("Sources")
    )
    toolchain.set(
        project.providers.gradleProperty(TOOLCHAIN_PROPERTY)
            .orElse(project.providers.gradleProperty(TOOLCHAIN_DEFAULT_PROPERTY))
    )
    swiftImage.set(project.providers.gradleProperty(SWIFT_IMAGE_PROPERTY))
}

/**
 * Exports one study bundle archive per study variant from the `MyHeartCounts-StudyDefinitions`
 * submodule into a directory the app packages as assets.
 *
 * The archive is produced by the same Swift exporter the iOS app ships and has the same format the
 * app downloads at runtime, so both platforms package and unpack the bundle the study definitions
 * describe at the commit the submodule pins — nothing generated from them is committed here.
 *
 * The exporter runs on a Swift toolchain found on `PATH`, or in a container built from
 * [swiftImage] when there is none, which is what lets a machine without Xcode and a Linux CI runner
 * export the same bundle. Select one explicitly with `-PstudyBundleToolchain=swift|docker`.
 */
@CacheableTask
abstract class MHCExportStudyBundle : DefaultTask() {

    /**
     * The sources the exported bundle is a function of: the package manifest and everything it builds.
     */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val exporterSources: ConfigurableFileCollection

    /**
     * The study variants to export, each with the archive name the exporter writes for it, used to
     * verify every export landed where the app expects it.
     */
    @get:Input
    abstract val bundleNames: MapProperty<String, String>

    /**
     * Container image supplying the Swift toolchain when the export does not run on the host.
     */
    @get:Input
    abstract val swiftImage: Property<String>

    /**
     * Which toolchain to export with: `auto`, `swift` or `docker`.
     */
    @get:Input
    abstract val toolchain: Property<String>

    @get:Internal
    abstract val packageDirectory: DirectoryProperty

    @get:Internal
    abstract val rootDirectory: DirectoryProperty

    @get:Internal
    abstract val scratchDirectory: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @get:Inject
    abstract val execOperations: ExecOperations

    @TaskAction
    fun export() {
        val packageDirectory = packageDirectory.get().asFile
        checkOutSubmodule(packageDirectory)

        val outputDirectory = outputDirectory.get().asFile
        outputDirectory.deleteRecursively()
        outputDirectory.mkdirs()
        val scratchDirectory = scratchDirectory.get().asFile.also { it.mkdirs() }

        val toolchain = resolveToolchain()
        bundleNames.get().forEach { (studyVariant, archiveName) ->
            when (toolchain) {
                Toolchain.SWIFT -> exportWithSwift(studyVariant, packageDirectory, scratchDirectory, outputDirectory)
                Toolchain.DOCKER -> exportWithDocker(studyVariant, packageDirectory, scratchDirectory, outputDirectory)
                else -> error("Unhandled toolchain: $toolchain")
            }

            check(outputDirectory.resolve(archiveName).isFile) {
                "The exporter did not write '$archiveName' for the '$studyVariant' variant into $outputDirectory. " +
                    "Either the submodule renamed the bundle archive or $BUNDLE_NAMES_PROPERTY is stale."
            }
        }
    }

    /**
     * Populates the submodule when the checkout left it empty, so a fresh clone and a CI runner that
     * checked out without submodules both export from the pinned commit rather than failing.
     */
    private fun checkOutSubmodule(packageDirectory: File) {
        if (packageDirectory.resolve("Package.swift").isFile) {
            return
        }
        logger.lifecycle("Checking out the study definitions submodule at $packageDirectory")
        execOperations.exec {
            commandLine("git", "submodule", "update", "--init", "--", packageDirectory.absolutePath)
            workingDir = rootDirectory.get().asFile
        }
        check(packageDirectory.resolve("Package.swift").isFile) {
            "No Swift package at $packageDirectory. Run 'git submodule update --init' and try again."
        }
    }

    private fun exportWithSwift(
        studyVariant: String,
        packageDirectory: File,
        scratchDirectory: File,
        outputDirectory: File,
    ) {
        execOperations.exec {
            commandLine(
                "swift", "run",
                *BUILD_SYSTEM_ARGUMENTS,
                "--package-path", packageDirectory.absolutePath,
                "--scratch-path", scratchDirectory.absolutePath,
                EXPORTER_PRODUCT, "export",
                VARIANT_OPTION, studyVariant,
                outputDirectory.absolutePath
            )
        }
    }

    private fun exportWithDocker(
        studyVariant: String,
        packageDirectory: File,
        scratchDirectory: File,
        outputDirectory: File,
    ) {
        logger.lifecycle("Exporting the '$studyVariant' study bundle in ${swiftImage.get()}")
        execOperations.exec {
            commandLine(
                buildList {
                    add("docker")
                    add("run")
                    add("--rm")
                    // Bind mounts inherit the container's user, so claim them for whoever runs the build.
                    posixOwner(outputDirectory)?.let { owner ->
                        add("--user")
                        add(owner)
                    }
                    add("--env")
                    add("HOME=/tmp")
                    addAll(mount(packageDirectory, CONTAINER_PACKAGE_PATH))
                    addAll(mount(scratchDirectory, CONTAINER_SCRATCH_PATH))
                    addAll(mount(outputDirectory, CONTAINER_OUTPUT_PATH))
                    add(swiftImage.get())
                    addAll(
                        listOf(
                            "swift", "run",
                            *BUILD_SYSTEM_ARGUMENTS,
                            "--package-path", CONTAINER_PACKAGE_PATH,
                            "--scratch-path", CONTAINER_SCRATCH_PATH,
                            EXPORTER_PRODUCT, "export",
                            VARIANT_OPTION, studyVariant,
                            CONTAINER_OUTPUT_PATH
                        )
                    )
                }
            )
        }
    }

    private fun resolveToolchain(): Toolchain {
        val requested = toolchain.getOrElse(Toolchain.AUTO.name.lowercase())
        return when (requested.lowercase()) {
            Toolchain.SWIFT.name.lowercase() -> Toolchain.SWIFT
            Toolchain.DOCKER.name.lowercase() -> Toolchain.DOCKER
            Toolchain.AUTO.name.lowercase() -> if (isOnPath("swift")) Toolchain.SWIFT else Toolchain.DOCKER
            else -> error(
                "Unknown toolchain '$requested'. Choose one of: " +
                    Toolchain.entries.joinToString { it.name.lowercase() }
            )
        }
    }

    private fun isOnPath(executable: String) = System.getenv("PATH")
        .orEmpty()
        .splitToSequence(File.pathSeparatorChar)
        .any { File(it, executable).canExecute() }

    private fun mount(directory: File, containerPath: String) =
        listOf("--volume", "${directory.absolutePath}:$containerPath")

    private fun posixOwner(directory: File): String? = runCatching {
        val attributes = Files.readAttributes(directory.toPath(), "unix:uid,unix:gid")
        "${attributes["uid"]}:${attributes["gid"]}"
    }.getOrNull()

    private enum class Toolchain { AUTO, SWIFT, DOCKER }

    private companion object {
        const val EXPORTER_PRODUCT = "MHCStudyDefinitionExporterCLI"
        const val VARIANT_OPTION = "--variant"
        const val CONTAINER_PACKAGE_PATH = "/package"
        const val CONTAINER_SCRATCH_PATH = "/scratch"
        const val CONTAINER_OUTPUT_PATH = "/output"

        /**
         * Selects the native build engine, which honours platform conditions on transitive
         * dependencies; the default engine compiles Apple-only targets on Linux.
         */
        val BUILD_SYSTEM_ARGUMENTS = arrayOf("--build-system", "native")
    }
}
