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

package dev.karmakrafts.kcml.ir.k2

import dev.karmakrafts.kcml.api.ir.InternalIrApi
import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.api.ir.IrFactory
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.cli.common.ExitCode
import org.jetbrains.kotlin.cli.jvm.K2JVMCompiler
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.net.URLClassLoader
import java.nio.file.Files
import java.nio.file.Path
import java.util.jar.JarEntry
import java.util.jar.JarOutputStream
import kotlin.test.assertEquals

@OptIn(InternalIrApi::class)
private object FixtureIrApi : IrApi {
    val activeApi = ThreadLocal<IrApi>()

    override val factory: IrFactory
        get() = checkNotNull(activeApi.get()) { "No active IR fixture callback" }.factory

    init {
        IrApi.init(this)
    }
}

internal fun withFixtureIrApi(context: IrPluginContext, action: () -> Unit) {
    val activeApi = FixtureIrApi.activeApi
    check(activeApi.get() == null) { "Nested IR fixture callbacks are not supported" }
    activeApi.set(context.asKcmlIrApi())
    try {
        action()
    }
    finally {
        activeApi.remove()
    }
}

@OptIn(ExperimentalCompilerApi::class)
internal fun compileIrFixture(
    source: String,
    registrar: Class<out CompilerPluginRegistrar>,
    check: (ClassLoader) -> Unit = {}
) {
    val directory = Files.createTempDirectory("kcml-ir-compiler-")
    try {
        val sourceFile = Files.writeString(directory.resolve("Consumer.kt"), source)
        val plugin = directory.resolve("plugin.jar")
        JarOutputStream(Files.newOutputStream(plugin)).use { jar ->
            jar.putNextEntry(JarEntry("META-INF/services/${CompilerPluginRegistrar::class.java.name}"))
            jar.write("${registrar.name}\n".toByteArray())
            jar.closeEntry()
        }
        val classes = directory.resolve("classes")
        val stdlib = Path.of(Unit::class.java.protectionDomain.codeSource.location.toURI())
        val output = ByteArrayOutputStream()
        val exit = PrintStream(output, false, Charsets.UTF_8).use { stream ->
            K2JVMCompiler().exec(
                stream,
                "-no-stdlib",
                "-no-reflect",
                "-classpath",
                stdlib.toString(),
                "-Xplugin=$plugin",
                "-d",
                classes.toString(),
                sourceFile.toString()
            )
        }
        assertEquals(ExitCode.OK, exit, output.toString(Charsets.UTF_8))
        URLClassLoader(arrayOf(classes.toUri().toURL()), registrar.classLoader).use(check)
    }
    finally {
        directory.toFile().deleteRecursively()
    }
}