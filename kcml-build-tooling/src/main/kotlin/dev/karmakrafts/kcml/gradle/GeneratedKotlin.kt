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

package dev.karmakrafts.kcml.gradle

import com.squareup.kotlinpoet.FileSpec
import java.io.File

// KotlinPoet also escapes soft keywords. Only unescape names in contexts where they are identifiers.
private val quotedProperty =
    Regex("(?m)^([ \\t]*(?:(?:public|internal|protected|private|override) )*(?:val|var) )`(annotation|catch|delegate|file|finally|property|value)`(?=:)")
private val quotedDelegate = Regex("(?m)^([ \\t]+)`(delegate)`(?=:)")
private val quotedSetterParameter = Regex("(?m)^([ \\t]+set\\()`(value)`(?=\\))")

internal fun FileSpec.writeGeneratedKotlin(directory: File) {
    val packageDirectory = directory.resolve(packageName.replace('.', '/'))
    packageDirectory.mkdirs()
    val source = quotedProperty.replace(toString(), "$1$2")
    val withDelegate = quotedDelegate.replace(source, "$1$2")
    packageDirectory.resolve("$name.kt").writeText(quotedSetterParameter.replace(withDelegate, "$1$2"))
}