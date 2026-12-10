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

import dev.karmakrafts.kcml.api.psi.PsiLexer
import dev.karmakrafts.kcml.api.psi.element.PsiElementType
import dev.karmakrafts.kcml.psi.k2.element.asKcmlPsiElementType
import org.jetbrains.kotlin.com.intellij.lexer.Lexer

internal class K2PsiLexer(internal val delegate: Lexer) : PsiLexer {
    override val buffer: CharSequence get() = delegate.bufferSequence
    override val bufferEnd: Int get() = delegate.bufferEnd
    override val state: Int get() = delegate.state
    override val tokenType: PsiElementType? get() = delegate.tokenType?.asKcmlPsiElementType()
    override val tokenStart: Int get() = delegate.tokenStart
    override val tokenEnd: Int get() = delegate.tokenEnd

    override fun start(buffer: CharSequence, startOffset: Int, endOffset: Int, initialState: Int) {
        delegate.start(buffer, startOffset, endOffset, initialState)
    }

    override fun advance() {
        delegate.advance()
    }
}