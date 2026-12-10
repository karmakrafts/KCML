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

package dev.karmakrafts.kcml.fir.k2.element

import dev.karmakrafts.kcml.fir.k2.K2FirFactory
import dev.karmakrafts.kcml.fir.k2.createTestFirSession
import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension

private object TestKey : GeneratedDeclarationKey()

internal fun createElementTestFactory(): K2FirFactory =
    K2FirFactory(object : FirDeclarationGenerationExtension(createTestFirSession()) {}, TestKey)