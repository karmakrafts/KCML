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
import org.jetbrains.kotlin.fir.declarations.FirDeclaration as KotlinFirDeclaration
import org.jetbrains.kotlin.fir.expressions.FirExpression as KotlinFirExpression
import org.jetbrains.kotlin.fir.types.FirTypeRef as KotlinFirTypeRef

/** Wraps compiler FIR without copying it. Wrappers compare equal when they wrap the same node. */
fun KotlinFirElement.asKcmlFirElement(): FirElement = when (this) {
    is KotlinFirDeclaration -> asKcmlFirDeclaration()
    is KotlinFirExpression -> K2FirExpression(this)
    is KotlinFirTypeRef -> K2FirTypeRef(this)
    else -> K2Element(this)
}

/** Returns the underlying compiler FIR element; rejects elements from other providers. */
fun FirElement.asK2FirElement(): KotlinFirElement {
    require(this is K2Element<*>) { "Expected an element backed by K2 FIR" }
    return delegate
}

internal open class K2Element<T : KotlinFirElement>(internal val delegate: T) : FirElement {
    override val sourceStartOffset: Int? get() = delegate.source?.startOffset
    override val sourceEndOffset: Int? get() = delegate.source?.endOffset

    override val children: List<FirElement>
        get() = buildList {
            delegate.acceptChildren(object : FirVisitorVoid() {
                override fun visitElement(element: KotlinFirElement) {
                    add(element.asKcmlFirElement())
                }
            })
        }

    final override fun equals(other: Any?): Boolean = other is K2Element<*> && delegate === other.delegate
    final override fun hashCode(): Int = System.identityHashCode(delegate)
}