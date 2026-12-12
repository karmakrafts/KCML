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

import dev.karmakrafts.conventions.GitLabCI
import dev.karmakrafts.conventions.apache2License
import dev.karmakrafts.conventions.defaultDependencyLocking
import dev.karmakrafts.conventions.setRepository
import dev.karmakrafts.conventions.signPublications

plugins {
    alias(libs.plugins.dokka) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.kapt) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.shadow) apply false
    alias(libs.plugins.intelliJPlatform) apply false
    alias(libs.plugins.karmaConventions)
    base
    signing
    `maven-publish`
    id("dev.karmakrafts.kcml.buildtooling") apply false
    id("dev.karmakrafts.kcml.kcml-gradle-plugin") apply false
    id("dev.karmakrafts.kcml.kcml-gradle-dev-plugin") apply false
}

group = "dev.karmakrafts.kcml"
version = GitLabCI.getDefaultVersion(libs.versions.kcml)

// Just for convenience wire external build roots into main top level check task
tasks.named("check") {
    dependsOn(subprojects.map { "${it.path}:check" })
    dependsOn(gradle.includedBuild("kcml-gradle-plugin").task(":check"))
    dependsOn(gradle.includedBuild("kcml-gradle-dev-plugin").task(":check"))
}

subprojects {
    apply {
        plugin<PublishingPlugin>()
        plugin<SigningPlugin>()
    }

    group = rootProject.group
    version = rootProject.version
    if (GitLabCI.isCI) defaultDependencyLocking()

    publishing {
        apache2License()
        setRepository("github.com", "karmakrafts/kcml")
        with(GitLabCI) { karmaKraftsDefaults() }
    }

    signing {
        signPublications()
    }
}