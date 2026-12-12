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

package dev.karmakrafts.kcml.api.extension

/**
 * Finds a registered extension by its reified extension type.
 *
 * @param E concrete extension type.
 * @return the only registered instance of [E], or `null` if none or more than one are registered.
 */
public inline fun <reified E : Extension> ExtensionRegistry.find(): E? =
    all().singleOrNull { it::class == E::class } as? E

/**
 * Gets a registered extension by its reified extension type.
 *
 * @param E concrete extension type.
 * @return the matching registered extension.
 * @throws IllegalStateException if none or more than one instance of [E] is registered.
 */
public inline fun <reified E : Extension> ExtensionRegistry.get(): E =
    checkNotNull(find<E>()) { "Expected exactly one registered extension of type ${E::class}" }