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

package dev.karmakrafts.kcml.gradle.ir

internal val irGetEnumValue: IrNode = IrNode(
    "IrGetEnumValue",
    "expressions.IrGetEnumValue",
    "A reference to a Kotlin enum entry.",
    "IrExpression",
    properties = listOf(
        symbolReference("target", "IrEnumEntrySymbol", "The symbol of the enum entry being read.")
    )
)