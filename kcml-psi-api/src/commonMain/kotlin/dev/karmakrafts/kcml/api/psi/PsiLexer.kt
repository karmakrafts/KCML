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

package dev.karmakrafts.kcml.api.psi

import dev.karmakrafts.kcml.api.psi.element.PsiElementType

/** A restartable token stream. Offsets are UTF-16 indices into [buffer]. */
public interface PsiLexer {
    /** The input buffer supplied to [start]. */
    public val buffer: CharSequence

    /** The exclusive end of the input region in [buffer]. */
    public val bufferEnd: Int

    /** The lexer state at [tokenStart], used to resume lexing from that offset. */
    public val state: Int

    /** The current token's type, or `null` at end of input. */
    public val tokenType: PsiElementType?

    /** The inclusive start offset of the current token. */
    public val tokenStart: Int

    /** The exclusive end offset of the current token. */
    public val tokenEnd: Int

    /**
     * Starts lexing [buffer] from [startOffset] up to but not including [endOffset].
     * To restart at a token boundary, pass the saved [state] for that offset as [initialState].
     */
    public fun start(buffer: CharSequence, startOffset: Int = 0, endOffset: Int = buffer.length, initialState: Int = 0)

    /** Moves to the next token. */
    public fun advance()
}

/** The current token's text as it appears in the buffer, or `null` at end of input. */
public val PsiLexer.tokenText: String?
    get() = if (tokenType == null) null else buffer.subSequence(tokenStart, tokenEnd).toString()
