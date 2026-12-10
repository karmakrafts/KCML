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

/**
 * Modifiers for generated classes and callables.
 *
 * @property visibility Kotlin source visibility of the declaration.
 * @property modality Inheritance modifier, or `null` for the factory default (abstract for interfaces, final otherwise).
 * @property isOverride Whether to mark a member callable as `override`. Not valid for other declarations.
 */
public data class FirDeclarationStatus(
    public val visibility: FirVisibility = FirVisibility.PUBLIC,
    public val modality: FirModality? = null,
    public val isOverride: Boolean = false
)