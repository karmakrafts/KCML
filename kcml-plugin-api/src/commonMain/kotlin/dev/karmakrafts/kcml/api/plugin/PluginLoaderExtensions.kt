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

package dev.karmakrafts.kcml.api.plugin

/**
 * Finds a loaded plugin by its reified compiler-plugin type.
 *
 * @param P concrete compiler-plugin type.
 * @return the only loaded instance of [P], or `null` if none or more than one are loaded.
 */
public inline fun <reified P : CompilerPlugin> PluginLoader.findPlugin(): P? =
    allPlugins().asSequence().mapNotNull { findPlugin(it) }.singleOrNull { it::class == P::class } as? P

/**
 * Gets a loaded plugin by its reified compiler-plugin type.
 *
 * @param P concrete compiler-plugin type.
 * @return the matching loaded plugin.
 * @throws IllegalArgumentException if none or more than one instance of [P] is loaded.
 */
public inline fun <reified P : CompilerPlugin> PluginLoader.getPlugin(): P = requireNotNull(findPlugin<P>())