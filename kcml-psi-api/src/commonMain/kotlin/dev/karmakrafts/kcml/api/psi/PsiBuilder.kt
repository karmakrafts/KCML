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

/** A parser cursor over significant tokens, with markers for building nodes and rolling back parsing. */
public interface PsiBuilder {
    /** The source text being parsed. */
    public val originalText: CharSequence

    /** The current position as a UTF-16 offset into [originalText]. */
    public val currentOffset: Int

    /** The current significant token's type, or `null` at end of input. */
    public val tokenType: PsiElementType?

    /** The current significant token's text, or `null` at end of input. */
    public val tokenText: String?

    /** The most recently completed marker, or `null` if none exists. */
    public val latestDoneMarker: CompletedMarker?

    /** Returns whether there are no significant tokens left. */
    public fun eof(): Boolean

    /** Moves the cursor to the next significant token. */
    public fun advanceLexer()

    /** Returns the type [steps] significant tokens ahead, or `null` if there is no such token. */
    public fun lookAhead(steps: Int): PsiElementType?

    /** Returns the type [steps] tokens from the cursor, counting trivia, or `null` if out of bounds. */
    public fun rawLookup(steps: Int): PsiElementType?

    /** Changes the current token's type to [type] without advancing. */
    public fun remapCurrentToken(type: PsiElementType)

    /** Records a zero-width parser error with [message] at the cursor. */
    public fun error(message: String)

    /** Opens a marker at the current parser position. */
    public fun mark(): Marker

    /** An open marker that records where a syntax node can begin. */
    public interface Marker {
        /** Opens a new marker at this marker's starting position, enclosing this marker. */
        public fun precede(): Marker

        /** Discards this marker without creating a node or rewinding the cursor. */
        public fun drop()

        /** Restores the parser cursor and discards this marker and subsequent productions. */
        public fun rollbackTo()

        /** Completes this marker as a node of [type] ending at the cursor. */
        public fun done(type: PsiElementType)

        /** Completes this marker as an error node with [message], ending at the cursor. */
        public fun error(message: String)
    }

    /** A marker for a completed syntax node. Offsets are UTF-16 indices in the parser input. */
    public interface CompletedMarker {
        /** The completed node's syntax type. */
        public val type: PsiElementType

        /** The inclusive start of the node. */
        public val startOffset: Int

        /** The exclusive end of the node. */
        public val endOffset: Int

        /** Removes this node wrapper, if supported, without discarding its contents or rewinding the cursor. */
        public fun drop()
    }
}