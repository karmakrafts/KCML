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
 * Declares a dependency for a KCML extension class.
 *
 * The KCML plugin processor generates [Extension.dependencies] from these repeatable annotations unless the
 * class declares the property explicitly. Apply the KCML Gradle development plugin to enable generation.
 *
 * @property id identifier of the extension on which the annotated extension depends.
 * @property isRequired whether the annotated extension is invalid when the dependency is unavailable.
 * @property order execution order of the annotated extension relative to the dependency.
 */
@Repeatable
@Retention(AnnotationRetention.SOURCE)
@Target(AnnotationTarget.CLASS)
public annotation class ExtensionDependsOn( // @formatter:off
    public val id: String,
    public val isRequired: Boolean = true,
    public val order: Order = Order.AFTER
) // @formatter:on
