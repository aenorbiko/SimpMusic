import java.util.Properties

val isFullBuild: Boolean =
    try {
        extra["isFullBuild"] == "true"
    } catch (e: Exception) {
        false
    }

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.sentry.gradle)
    alias(libs.plugins.compose.compiler)
}

android {
    // Build this one feature as a separate Android app without overwriting either
    // the stable Enhanced app or the unrelated radio-cache Lab app.
    val isPlaylistExperiment = providers.gradleProperty("simpmusicPlaylistsExperimental").orNull == "true"
    val isIdentityExperiment = providers.gradleProperty("simpmusicIdentityExperimental").orNull == "true"
    val isSpeedExperiment = providers.gradleProperty("simpmusicSpeedExperimental").orNull == "true"
    val isUpdatesExperiment = providers.gradleProperty("simpmusicUpdatesExperimental").orNull == "true"
    val isAboutExperiment = providers.gradleProperty("simpmusicAboutExperimental").orNull == "true"
    val isRestoreExperiment = providers.gradleProperty("simpmusicRestoreExperimental").orNull == "true"
    val isRelevanceV2Experiment = providers.gradleProperty("simpmusicRelevanceV2Experimental").orNull == "true"
    val isAnonymousRadioExperiment = providers.gradleProperty("simpmusicAnonymousRadioExperimental").orNull == "true"
    val isRadioStatisticsExperiment = providers.gradleProperty("simpmusicRadioStatisticsExperimental").orNull == "true"
    val isFullTrackExperiment = providers.gradleProperty("simpmusicFullTrackExperimental").orNull == "true"
    val isTrackDeduplicationExperiment = providers.gradleProperty("simpmusicTrackDeduplicationExperimental").orNull == "true"
    val isQueueManagementExperiment = providers.gradleProperty("simpmusicQueueManagementExperimental").orNull == "true"
    val isStartRadioExperiment = providers.gradleProperty("simpmusicStartRadioExperimental").orNull == "true"
    // Reuse the installed Start Radio Lab identity for all future development APKs.
    val isSharedLab = providers.gradleProperty("simpmusicSharedLabExperimental").orNull == "true"
    val isEnhancedStable = providers.gradleProperty("simpmusicEnhancedBuildChannel").orNull == "Enhanced Stable"
    // During development, build only the ARM64 APK that we actually test/publish.
    // Restore every Android ABI and the universal APK with -PsimpmusicAllAndroidAbis=true.
    val allAndroidAbis = providers.gradleProperty("simpmusicAllAndroidAbis").orNull == "true"
    val abis = if (allAndroidAbis) arrayOf("armeabi-v7a", "arm64-v8a", "x86_64") else arrayOf("arm64-v8a")

    // Stable signing key comes only from a private GitHub Actions secret.
    // A build without that secret remains a temporary-key debug build.
    val enhancedSigningDir = System.getenv("SIMP_SIGNING_DIR")
        ?.takeIf { it.isNotBlank() }
        ?.let { File(it) }
    val enhancedSigningProperties = enhancedSigningDir?.let { signingDir ->
        val credentials = File(signingDir, "signing.properties")
        if (credentials.isFile && File(signingDir, "simpmusic-enhanced.jks").isFile) {
            Properties().apply { credentials.inputStream().use { load(it) } }
        } else null
    }

    namespace = "com.maxrave.simpmusic"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.maxrave.simpmusic"
        // Choose the adaptive launcher artwork without changing package identity.
        val launcherBase = when {
            isSharedLab -> "enhanced_launcher_lab"
            isEnhancedStable -> "enhanced_launcher_stable"
            else -> "ic_launcher"
        }
        manifestPlaceholders["enhancedLauncherIcon"] = "@mipmap/$launcherBase"
        manifestPlaceholders["enhancedLauncherRoundIcon"] = "@mipmap/${launcherBase}_round"
        minSdk = 26
        targetSdk = 36
        versionCode =
            libs.versions.version.code
                .get()
                .toInt()
        versionName =
            libs.versions.version.name
                .get()
        vectorDrawables.useSupportLibrary = true
        multiDexEnabled = true

        @Suppress("UnstableApiUsage")
        androidResources {
            localeFilters +=
                listOf(
                    "en",
                    "vi",
                    "it",
                    "de",
                    "ru",
                    "tr",
                    "fi",
                    "pl",
                    "pt",
                    "fr",
                    "es",
                    "zh-rCN",
                    "id",
                    "in",
                    "ar",
                    "ja",
                    "zh-rTW",
                    "uk",
                    "iw",
                    "az",
                    "hi",
                    "th",
                    "nl",
                    "ko",
                    "ca",
                    "fa",
                    "bg",
                    "sv",
                    "hr",
                )
        }
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters.addAll(abis.toList())
        }
    }

    bundle {
        language {
            enableSplit = false
        }
    }

    signingConfigs {
        if (enhancedSigningDir != null && enhancedSigningProperties != null) {
            create("simpmusicEnhanced") {
                storeFile = File(enhancedSigningDir, "simpmusic-enhanced.jks")
                storeType = "PKCS12"
                storePassword = enhancedSigningProperties.getProperty("storePassword")
                keyAlias = enhancedSigningProperties.getProperty("keyAlias")
                keyPassword = enhancedSigningProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            splits {
                abi {
                    // AGP rejects the same single ABI in both ndk filters and splits.
                    // ARM64 development builds use only the NDK filter, no APK splits.
                    isEnable = allAndroidAbis
                    reset()
                    isUniversalApk = allAndroidAbis
                    if (allAndroidAbis) include(*abis)
                }
            }
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = when {
                isSharedLab -> ".dev.startradio"
                isStartRadioExperiment -> ".dev.startradio"
                isQueueManagementExperiment -> ".dev.queuemanagement"
                isFullTrackExperiment -> ".dev.fulltrack"
                isTrackDeduplicationExperiment -> ".dev.trackdedup"
                isRadioStatisticsExperiment -> ".dev.radiostatistics"
                isAnonymousRadioExperiment -> ".dev.anonymousradio"
                isRelevanceV2Experiment -> ".dev.relevance2"
                isRestoreExperiment -> ".dev.restore"
                isAboutExperiment -> ".dev.about"
                isUpdatesExperiment -> ".dev.updates"
                isSpeedExperiment -> ".dev.speed"
                isIdentityExperiment -> ".dev.identity"
                isPlaylistExperiment -> ".dev.playlists"
                else -> ".dev"
            }
            versionNameSuffix = when {
                isSharedLab -> "-lab"
                isStartRadioExperiment -> "-start-radio-lab"
                isQueueManagementExperiment -> "-queue-management-lab"
                isFullTrackExperiment -> "-full-track-lab"
                isTrackDeduplicationExperiment -> "-track-dedup-lab"
                isRadioStatisticsExperiment -> "-radio-statistics-lab"
                isAnonymousRadioExperiment -> "-anonymous-radio-lab"
                isRelevanceV2Experiment -> "-relevance-v2-lab"
                isRestoreExperiment -> "-restore-lab"
                isAboutExperiment -> "-about-lab"
                isUpdatesExperiment -> "-updates-lab"
                isSpeedExperiment -> "-speed-lab"
                isIdentityExperiment -> "-identity-lab"
                isPlaylistExperiment -> "-playlists-lab"
                else -> "-dev"
            }
            // Stable key allows updates over earlier versions signed with it.
            if (enhancedSigningProperties != null) {
                signingConfig = signingConfigs.getByName("simpmusicEnhanced")
            }
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    // enable view binding
    buildFeatures {
        viewBinding = true
        compose = true
        buildConfig = true
    }
    packaging {
        jniLibs.useLegacyPackaging = true
        jniLibs.excludes +=
            listOf(
                "META-INF/META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/license.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
                "META-INF/notice.txt",
                "META-INF/ASL2.0",
                "META-INF/asm-license.txt",
                "META-INF/notice",
                "META-INF/*.kotlin_module",
            )
        resources {
            excludes += "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
            // kuromoji ships the SAME META-INF/CONTRIBUTORS.md and META-INF/LICENSE.md in both
            // kuromoji-ipadic and the kuromoji-core it depends on, and mergeDebugJavaResource
            // refuses to pick between two files at one path. Excluded by pattern rather than by
            // name: dropping only CONTRIBUTORS.md moves the failure to LICENSE.md on the next
            // build. Nothing here is code — these are documentation files.
            excludes += "META-INF/*.md"
            // kuromoji's ipadic dictionary is ~13 MB of .bin resources — the whole reason the APK
            // grew by 14.4 MB. Android fetches the same eight files on demand instead (see
            // KuromojiDictionary in lyricsService androidMain), so the classpath copies are
            // dropped here. Desktop is untouched: its jars keep the resources and kuromoji's
            // default classpath resolver keeps working there.
            excludes += "com/atilika/kuromoji/ipadic/*.bin"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugaring)
    val debugImplementation = "debugImplementation"
    debugImplementation(libs.ui.tooling)
    implementation(libs.activity.compose)

    // Custom Activity On Crash
    implementation(libs.customactivityoncrash)

    // Easy Permissions
    implementation(libs.easypermissions)

    // Legacy Support
    implementation(libs.legacy.support.v4)
    // Coroutines
    implementation(libs.coroutines.android)

    // Glance
    implementation(libs.glance)
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)

    implementation(projects.composeApp)
    implementation(projects.data)

    if (isFullBuild) {
        implementation(projects.crashlytics)
    } else {
        implementation(projects.crashlyticsEmpty)
    }
}

sentry {
    org.set("simpmusic")
    projectName.set("android")
    ignoredFlavors.set(setOf("foss"))
    ignoredBuildTypes.set(setOf("debug"))
    autoInstallation.enabled = false
    if (isFullBuild) {
        val token =
            try {
                println("Full build detected, enabling Sentry Auth Token")
                val properties = Properties()
                properties.load(rootProject.file("local.properties").inputStream())
                properties.getProperty("SENTRY_AUTH_TOKEN")
            } catch (e: Exception) {
                println("Failed to load SENTRY_AUTH_TOKEN from local.properties: ${e.message}")
                null
            }
        authToken.set(token ?: "")
        includeProguardMapping.set(true)
        // Pull requests from forks get no secrets: build without uploading instead of failing on a 401.
        autoUploadProguardMapping.set(!token.isNullOrBlank())
    } else {
        includeProguardMapping.set(false)
        autoUploadProguardMapping.set(false)
        uploadNativeSymbols.set(false)
        includeDependenciesReport.set(false)
        includeSourceContext.set(false)
        includeNativeSources.set(false)
        // FOSS ships no Sentry SDK: injected AppStartMetrics calls crash it at launch.
        tracingInstrumentation.enabled.set(false)
    }
    telemetry.set(false)
}

if (!isFullBuild) {
    abstract class CleanSentryMetaTask : DefaultTask() {
        @get:InputFiles
        abstract val assetDirectories: ConfigurableFileCollection

        @get:Internal
        abstract val buildDirectory: DirectoryProperty

        @TaskAction
        fun execute() {
            assetDirectories.forEach { assetDir ->
                val sentryFile = File(assetDir, "sentry-debug-meta.properties")
                if (sentryFile.exists()) {
                    sentryFile.delete()
                    println("Deleted: ${sentryFile.absolutePath}")
                }
            }

            val dirName = "release/mergeReleaseAssets"
            val injectDirName = "release/injectSentryDebugMetaPropertiesIntoAssetsRelease"
            println("Cleaning Sentry meta files in build directories")
            println("Build directory: ${buildDirectory.asFile.get().absolutePath}")

            val buildAssetsDir = File(buildDirectory.asFile.get(), "intermediates/assets/$dirName")
            println("Checking directory buildAssetsDir: ${buildAssetsDir.absolutePath}")
            val sentryFile = File(buildAssetsDir, "sentry-debug-meta.properties")
            if (sentryFile.exists()) {
                sentryFile.delete()
                println("Deleted: ${sentryFile.absolutePath}")
            }

            val injectBuildAssetsDir = File(buildDirectory.asFile.get(), "intermediates/assets/$injectDirName")
            println("Checking directory injectBuildAssetsDir: ${injectBuildAssetsDir.absolutePath}")
            val injectSentryFile = File(injectBuildAssetsDir, "sentry-debug-meta.properties")
            if (injectSentryFile.exists()) {
                injectSentryFile.delete()
                println("Deleted: ${injectSentryFile.absolutePath}")
                val sentryFile = File(injectBuildAssetsDir, "sentry-debug-meta.properties")
                sentryFile.writeText("")
                println("✓ Overwritten: ${sentryFile.absolutePath}")
            }
        }
    }

    val cleanSentryMetaTask =
        tasks.register<CleanSentryMetaTask>("cleanSentryMetaForRelease") {
            assetDirectories.from(android.sourceSets.flatMap { it.assets.directories })
            buildDirectory.set(layout.buildDirectory)
        }
    // Lazy on purpose: whenTaskAdded creates every task as it is registered, and AGP 9.5.0's
    // Compose Preview task throws while it is created unless unit tests include Android resources.
    tasks.named { it.contains("injectSentryDebugMetaPropertiesIntoAssetsRelease") }.configureEach {
        finalizedBy(cleanSentryMetaTask)
    }
}