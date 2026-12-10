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

package dev.karmakrafts.kcml.psi.k2

import dev.karmakrafts.kcml.api.psi.PsiBuilder
import dev.karmakrafts.kcml.api.psi.element.PsiElementType
import dev.karmakrafts.kcml.psi.k2.element.asKcmlPsiElementType
import dev.karmakrafts.kcml.psi.k2.element.requireK2Type
import org.jetbrains.kotlin.com.intellij.lang.LighterASTNode
import org.jetbrains.kotlin.com.intellij.lang.PsiBuilder as IjPsiBuilder

internal class K2PsiBuilder(internal val delegate: IjPsiBuilder) : PsiBuilder {
    override val originalText: CharSequence get() = delegate.originalText
    override val currentOffset: Int get() = delegate.currentOffset
    override val tokenType: PsiElementType? get() = delegate.tokenType?.asKcmlPsiElementType()
    override val tokenText: String? get() = delegate.tokenText
    override val latestDoneMarker: PsiBuilder.CompletedMarker? get() = delegate.latestDoneMarker?.let(::CompletedMarker)

    override fun eof(): Boolean = delegate.eof()

    override fun advanceLexer() {
        delegate.advanceLexer()
    }

    override fun lookAhead(steps: Int): PsiElementType? = delegate.lookAhead(steps)?.asKcmlPsiElementType()

    override fun rawLookup(steps: Int): PsiElementType? = delegate.rawLookup(steps)?.asKcmlPsiElementType()

    override fun remapCurrentToken(type: PsiElementType) {
        delegate.remapCurrentToken(type.requireK2Type())
    }

    override fun error(message: String) {
        delegate.error(message)
    }

    override fun mark(): PsiBuilder.Marker = Marker(delegate.mark())

    private class Marker(private val delegate: IjPsiBuilder.Marker) : PsiBuilder.Marker {
        override fun precede(): PsiBuilder.Marker = Marker(delegate.precede())

        override fun drop() {
            delegate.drop()
        }

        override fun rollbackTo() {
            delegate.rollbackTo()
        }

        override fun done(type: PsiElementType) {
            delegate.done(type.requireK2Type())
        }

        override fun error(message: String) {
            delegate.error(message)
        }
    }

    private class CompletedMarker(private val delegate: LighterASTNode) : PsiBuilder.CompletedMarker {
        override val type: PsiElementType get() = delegate.tokenType.asKcmlPsiElementType()
        override val startOffset: Int get() = delegate.startOffset
        override val endOffset: Int get() = delegate.endOffset

        override fun drop() {
            check(delegate is IjPsiBuilder.Marker) { "The completed K2 PSI node does not support dropping its marker" }
            delegate.drop()
        }
    }
}