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

import dev.karmakrafts.kcml.api.psi.element.PsiDeclaration
import dev.karmakrafts.kcml.api.psi.element.PsiElementType
import dev.karmakrafts.kcml.api.psi.element.PsiExpression
import dev.karmakrafts.kcml.api.psi.element.PsiFile
import dev.karmakrafts.kcml.api.psi.element.PsiKeywordType
import dev.karmakrafts.kcml.api.psi.element.PsiSingleValueTokenType

/** Creates source PSI in the host's language and context, without writing files to disk. */
public interface PsiFactory {
    /** Creates an in-memory file named [name] by parsing [text]. */
    public fun createFile(name: String, text: String): PsiFile

    /** Parses [text] as an expression. */
    public fun createExpression(text: String): PsiExpression

    /** Parses [text] as a declaration. */
    public fun createDeclaration(text: String): PsiDeclaration

    /** Parses [text] as a new file with the same [PsiFile.originalFile] as [file], leaving [file] unchanged. */
    public fun reparse(file: PsiFile, text: String): PsiFile

    /** Returns a fresh, unstarted lexer. */
    public fun createLexer(): PsiLexer

    /** Creates a distinct token or node type labeled [debugName]. Reuse the type and compare it with `==`. */
    public fun createElementType(debugName: String): PsiElementType

    /** Creates a distinct lexer token. Create it once and reuse it. */
    public fun createToken(debugName: String): PsiElementType

    /** Creates a distinct lexer token with a fixed [spelling]. */
    public fun createSingleValueToken(debugName: String, spelling: String): PsiSingleValueTokenType

    /** Creates a distinct keyword token with a fixed [spelling]. */
    public fun createKeyword(debugName: String, spelling: String, isSoft: Boolean = false): PsiKeywordType
}

/**
 * Applies [replacements] using offsets in the original text and reparses once without editing [file].
 * Returns [file] unchanged if there are no replacements.
 *
 * @throws IllegalArgumentException if ranges overlap or extend beyond the file text.
 */
public fun PsiFactory.replaceSyntax(file: PsiFile, replacements: Collection<Pair<PsiTextRange, String>>): PsiFile {
    if (replacements.isEmpty()) return file
    val text = file.text
    val sorted = replacements.sortedWith(compareBy({ it.first.startOffset }, { it.first.endOffset }))
    var previousEnd = 0
    for ([range, _] in sorted) {
        require(range.startOffset >= previousEnd && range.endOffset <= text.length) {
            "Syntax replacement ranges must not overlap and must lie within the source file"
        }
        previousEnd = range.endOffset
    }
    val result = buildString {
        var start = 0
        for ([range, replacement] in sorted) {
            append(text, start, range.startOffset)
            append(replacement)
            start = range.endOffset
        }
        append(text, start, text.length)
    }
    return reparse(file, result)
}