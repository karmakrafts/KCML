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

import dev.karmakrafts.kcml.api.util.Order

/**
 * Declares an ordering dependency between KCML extensions.
 *
 * KCML resolves these declarations before dispatching compiler extension callbacks so extensions
 * can run in a compatible order.
 */
public interface ExtensionDependency {
    /** Identifier of the extension on which the declaring extension depends. */
    public val id: String

    /** Whether KCML must reject the declaring extension when this dependency is unavailable. */
    public val required: Boolean

    /** Execution order of the declaring extension relative to this dependency. */
    public val order: Order
}

/** Creates an extension dependency for manually implemented or compiler-generated metadata. */
public fun ExtensionDependency(id: String, required: Boolean = true, order: Order = Order.AFTER): ExtensionDependency =
    DefaultExtensionDependency(id, required, order)

private data class DefaultExtensionDependency(
    override val id: String, override val required: Boolean, override val order: Order
) : ExtensionDependency