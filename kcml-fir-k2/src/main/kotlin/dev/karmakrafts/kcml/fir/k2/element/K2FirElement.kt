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

import dev.karmakrafts.kcml.api.fir.element.FirElement
import org.jetbrains.kotlin.fir.visitors.FirVisitorVoid
import org.jetbrains.kotlin.fir.FirElement as KotlinFirElement

/** Wraps compiler FIR without copying it. Wrappers compare equal when they wrap the same node. */
fun KotlinFirElement.asKcmlFirElement(): FirElement = wrapK2FirElement()

/** Returns the underlying compiler FIR element; rejects elements from other providers. */
fun FirElement.asK2FirElement(): KotlinFirElement {
    require(this is K2Element<*>) { "Expected an element backed by K2 FIR" }
    return delegate
}

internal fun KotlinFirElement.kcmlFirChildren(): List<FirElement> = buildList {
    acceptChildren(object : FirVisitorVoid() {
        override fun visitElement(element: KotlinFirElement) {
            add(element.asKcmlFirElement())
        }
    })
}