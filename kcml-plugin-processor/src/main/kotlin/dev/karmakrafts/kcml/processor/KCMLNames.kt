/*
 * Copyright 2026 Karma Krafts
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.karmakrafts.kcml.processor

import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

internal object KCMLNames {
    private val extensionPackage: FqName = FqName("dev.karmakrafts.kcml.api.extension")

    val extensionIdMarker: ClassId = ClassId(extensionPackage, Name.identifier("ExtensionId"))
    val extensionDependencyMarker: ClassId = ClassId(extensionPackage, Name.identifier("ExtensionDependsOn"))
    val dependencyType: ClassId = ClassId(extensionPackage, Name.identifier("ExtensionDependency"))
    val dependencyFactory: CallableId = CallableId(extensionPackage, dependencyType.shortClassName)
    val listOf: CallableId = CallableId(FqName("kotlin.collections"), Name.identifier("listOf"))

    val id: Name = Name.identifier("id")
    val dependencies: Name = Name.identifier("dependencies")
    val dependencyMarkerParameters: List<Name> = listOf(id, Name.identifier("isRequired"), Name.identifier("order"))
}