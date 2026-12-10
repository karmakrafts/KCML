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

package dev.karmakrafts.kcml.api.fir

/** The kinds of classifiers a [FirFactory] can generate. */
public enum class FirClassKind {
    // @formatter:off
    /** An ordinary `class` declaration. */
    CLASS,

    /** An `interface` declaration. */
    INTERFACE,

    /** A singleton `object` declaration. */
    OBJECT,

    /** An `enum class` declaration. */
    ENUM_CLASS,

    /** An `annotation class` declaration. */
    ANNOTATION_CLASS
    // @formatter:on
}