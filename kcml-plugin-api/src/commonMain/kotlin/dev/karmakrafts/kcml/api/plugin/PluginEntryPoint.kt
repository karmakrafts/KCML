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

import dev.karmakrafts.kcml.api.InternalKcmlApi

/**
 * This interface models a stable ABI for all non-JVM plugin targets,
 * to allow a loader to hook into the plugin entry point without things like a `ServiceLoader`.
 *
 * **If you change this interface, ensure to keep the changes in sync with the
 * `kcml-gradle-dev-plugin` code generation.**
 *
 * This interface should never be implemented directly.
 */
@InternalKcmlApi
public interface PluginEntryPoint {
    public operator fun invoke(callback: (CompilerPlugin, PluginMetadata) -> Unit)
}