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

package dev.karmakrafts.kcml.target

import dev.karmakrafts.kcml.api.target.NativeArchitectureConfiguration
import dev.karmakrafts.kcml.api.target.NativeBinaryFormat
import dev.karmakrafts.kcml.api.target.NativeCompileTarget
import dev.karmakrafts.kcml.api.target.NativePlatform
import dev.karmakrafts.kcml.target.proto.NativeTargetDescriptor
import dev.karmakrafts.kcml.util.kcmlNativeTarget
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.CompilerConfigurationKey
import org.jetbrains.kotlin.konan.config.NativeConfigurationKeys
import org.jetbrains.kotlin.konan.config.konanTarget
import org.jetbrains.kotlin.konan.target.KonanTarget
import kotlin.io.path.Path
import kotlin.io.path.readText

internal class NativeTargetConfiguration(
    val target: KonanTarget, val architecture: NativeArchitectureConfiguration, val explicitTarget: Boolean
) {
    companion object {
        private val key: CompilerConfigurationKey<NativeTargetConfiguration> =
            CompilerConfigurationKey.create("kcmlResolvedNativeTarget")
        private val architectureKey: CompilerConfigurationKey<NativeArchitectureConfiguration> =
            CompilerConfigurationKey.create("kcmlResolvedNativeArchitecture")
        private val targetKey: CompilerConfigurationKey<KonanTarget> =
            CompilerConfigurationKey.create("kcmlSelectedKonanTarget")

        fun architecture(configuration: CompilerConfiguration): NativeArchitectureConfiguration? =
            configuration[architectureKey]

        fun selectedTarget(configuration: CompilerConfiguration): KonanTarget? = configuration[targetKey]

        fun get(configuration: CompilerConfiguration): NativeTargetConfiguration? {
            var nativeConfig = configuration[key]
            if (nativeConfig != null) return nativeConfig

            val descriptorPath = configuration.kcmlNativeTarget ?: return null
            val payload = Path(descriptorPath).readText(Charsets.UTF_8)
            val descriptor = NativeTargetDescriptor.json.decodeFromString<NativeTargetDescriptor>(payload)
            val target = NativePlatform(
                descriptor.name,
                with(descriptor.family) {
                    NativePlatform.Family(name, exeSuffix, dynamicPrefix, dynamicSuffix, staticPrefix, staticSuffix)
                },
                with(descriptor.architecture) { NativePlatform.Architecture(name, bitness) }
            ).toKonanTarget()

            val llvm = descriptor.llvm
            val settings = NativeArchitectureConfiguration().apply {
                targetTriple = llvm.targetTriple
                cpu = llvm.cpu
                features = llvm.features
                dataLayout = llvm.dataLayout
                binaryFormat = llvm.binaryFormat?.let(NativeBinaryFormat::valueOf)
                supports64BitAtomics = llvm.supports64BitAtomics
                supportsUnalignedAccess = llvm.supportsUnalignedAccess
                properties += llvm.properties
                validate()
            }

            nativeConfig = NativeTargetConfiguration(target, settings, descriptor.explicitTarget)
            configuration.put(key, nativeConfig)
            return nativeConfig
        }

        @Suppress("KCML_TARGET_SPECIFIC_CODE")
        fun configure(target: NativeCompileTarget, configuration: CompilerConfiguration): NativeCompileTarget {
            val explicit = get(configuration)
            val settings = if (explicit == null) target.architecture
            else NativeArchitectureConfiguration().apply {
                target.architecture?.let { arch ->
                    targetTriple = arch.targetTriple
                    cpu = arch.cpu
                    features = arch.features
                    dataLayout = arch.dataLayout
                    binaryFormat = arch.binaryFormat
                    supports64BitAtomics = arch.supports64BitAtomics
                    supportsUnalignedAccess = arch.supportsUnalignedAccess
                    properties.putAll(arch.properties)
                }
                explicit.architecture.let { arch ->
                    arch.targetTriple?.let { targetTriple = it }
                    arch.cpu?.let { cpu = it }
                    arch.features?.let { features = it }
                    arch.dataLayout?.let { dataLayout = it }
                    arch.binaryFormat?.let { binaryFormat = it }
                    arch.supports64BitAtomics?.let { supports64BitAtomics = it }
                    arch.supportsUnalignedAccess?.let { supportsUnalignedAccess = it }
                    properties.putAll(arch.properties)
                }
            }

            val platform = target.platform
            val explicitTarget = explicit?.takeIf { it.explicitTarget }?.target
            val selected = explicitTarget ?: explicit?.target?.takeIf { it.describe() == platform } ?: platform.toKonanTarget()
            val selectedPlatform = selected.describe()
            val samePlatform = platform == selectedPlatform ||
                (KonanTarget.predefinedTargets[platform.name] === selected &&
                    (platform.family == null || platform.family == selectedPlatform.family) &&
                    (platform.architecture == null || platform.architecture == selectedPlatform.architecture))
            val resolved = if (explicitTarget == null || samePlatform) target else object : NativeCompileTarget by target {
                override val platform: NativePlatform = selectedPlatform
                override val architecture: NativeArchitectureConfiguration? = settings
            }

            configuration.konanTarget = selected.name
            configuration.put(targetKey, selected)
            settings?.let { settings ->
                settings.validate()
                val properties =
                    configuration[NativeConfigurationKeys.OVERRIDE_KONAN_PROPERTIES].orEmpty().toMutableMap()
                properties.putAll(settings.properties)
                val name = selected.name
                settings.targetTriple?.let { properties["targetTriple.$name"] = it }
                settings.cpu?.let { properties["targetCpu.$name"] = it }
                settings.features?.let { properties["targetCpuFeatures.$name"] = it }
                configuration.put(NativeConfigurationKeys.OVERRIDE_KONAN_PROPERTIES, properties)
                configuration.put(architectureKey, settings)
            }
            return resolved
        }
    }
}