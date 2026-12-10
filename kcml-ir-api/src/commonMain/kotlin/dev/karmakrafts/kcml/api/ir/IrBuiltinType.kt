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

package dev.karmakrafts.kcml.api.ir

/** Common Kotlin built-in types usable during IR generation. */
public enum class IrBuiltinType {
    // @formatter:off
    /** The non-null top type, `kotlin.Any`. */
    ANY,
    /** The uninhabited bottom type, `kotlin.Nothing`. */
    NOTHING,
    /** The single-valued type `kotlin.Unit`. */
    UNIT,
    /** The logical value type `kotlin.Boolean`. */
    BOOLEAN,
    /** The UTF-16 code unit type `kotlin.Char`. */
    CHAR,
    /** The signed 8-bit integer type `kotlin.Byte`. */
    BYTE,
    /** The signed 16-bit integer type `kotlin.Short`. */
    SHORT,
    /** The signed 32-bit integer type `kotlin.Int`. */
    INT,
    /** The signed 64-bit integer type `kotlin.Long`. */
    LONG,
    /** The single-precision floating-point type `kotlin.Float`. */
    FLOAT,
    /** The double-precision floating-point type `kotlin.Double`. */
    DOUBLE,
    /** The text type `kotlin.String`. */
    STRING
    // @formatter:on
}