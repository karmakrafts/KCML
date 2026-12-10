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
import dev.karmakrafts.kcml.psi.k2.element.requireK2Type
import org.jetbrains.kotlin.com.intellij.lexer.LexerBase
import org.jetbrains.kotlin.com.intellij.psi.tree.IElementType

internal class IjLexerAdapter(private val delegate: PsiLexer) : LexerBase() {
    override fun getBufferSequence(): CharSequence = delegate.buffer
    override fun getBufferEnd(): Int = delegate.bufferEnd
    override fun getState(): Int = delegate.state
    override fun getTokenType(): IElementType? = delegate.tokenType?.requireK2Type()
    override fun getTokenStart(): Int = delegate.tokenStart
    override fun getTokenEnd(): Int = delegate.tokenEnd
    override fun start(buffer: CharSequence, startOffset: Int, endOffset: Int, initialState: Int): Unit =
        delegate.start(buffer, startOffset, endOffset, initialState)

    override fun advance(): Unit = delegate.advance()
}