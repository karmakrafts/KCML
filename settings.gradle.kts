/*
 * Copyright 2026 Karma Krafts
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import java.time.Duration

rootProject.name = "kcml"

pluginManagement {
    includeBuild("kcml-build-tooling")
    includeBuild("kcml-gradle-plugin")
    includeBuild("kcml-gradle-dev-plugin")
    repositories {
        google()
        mavenCentral()
        mavenLocal()
        gradlePluginPortal()
        maven("https://central.sonatype.com/repository/maven-snapshots")
        maven("https://redirector.kotlinlang.org/maven/bootstrap")
    }
}

@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        mavenLocal()
        maven("https://central.sonatype.com/repository/maven-snapshots")
        maven("https://redirector.kotlinlang.org/maven/bootstrap")
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver") version "1.0.0"
    id("com.gradleup.nmcp.settings") version "1.6.2"
}

nmcpSettings {
    providers.environmentVariable("OSSRH_USERNAME").orNull?.let { username ->
        centralPortal {
            uploadSnapshotsParallelism = Runtime.getRuntime().availableProcessors() * 4
            this.username = username
            password = providers.environmentVariable("OSSRH_PASSWORD").get()
            validationTimeout = Duration.ofMinutes(30)
        }
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include("kcml-psi-api")
include("kcml-psi-k2")
include("kcml-fir-api")
include("kcml-fir-k2")
include("kcml-ir-api")
include("kcml-ir-k2")

include("kcml-plugin-metadata-api")
include("kcml-plugin-metadata")

include("kcml-hacks")
include("kcml-plugin-api")
include("kcml-plugin-loader")
include("kcml-plugin-processor")
include("kcml-agent")
include("kcml-agent-protocol")
include("kcml-target-protocol")
include("kcml-mixin-bridge")
include("kcml-mixin-api")
include("kcml-compiler-plugin")
include("kcml-example-plugin")
include("kcml-example-mp-project")
include("kcml-example-jvm-project")
include("kcml-iridium")
include("kcml-intellij-plugin")