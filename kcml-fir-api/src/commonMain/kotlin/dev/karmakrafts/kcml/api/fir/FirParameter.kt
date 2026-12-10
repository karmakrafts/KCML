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

import dev.karmakrafts.kcml.api.fir.element.FirType

/**
 * A value parameter to generate for a function or constructor.
 *
 * @property name Simple name of the parameter.
 * @property type Parameter type; for a vararg, pass the array type rather than the element type.
 * @property isVararg Whether to mark the parameter as `vararg`.
 * @property hasDefaultValue Whether to generate a throwing placeholder for the default value. Replace it in IR.
 */
public data class FirParameter(
    public val name: String,
    public val type: FirType,
    public val isVararg: Boolean = false,
    public val hasDefaultValue: Boolean = false
)