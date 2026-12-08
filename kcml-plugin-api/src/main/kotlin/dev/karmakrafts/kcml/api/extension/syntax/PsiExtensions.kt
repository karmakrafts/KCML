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

package dev.karmakrafts.kcml.api.extension.syntax

import dev.karmakrafts.kcml.api.ExperimentalKcmlApi
import org.jetbrains.kotlin.com.intellij.lang.PsiBuilder
import org.jetbrains.kotlin.com.intellij.openapi.util.TextRange
import org.jetbrains.kotlin.com.intellij.psi.PsiManager
import org.jetbrains.kotlin.com.intellij.psi.SingleRootFileViewProvider
import org.jetbrains.kotlin.idea.KotlinLanguage
import org.jetbrains.kotlin.lexer.KtKeywordToken
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtFile

/**
 * Consumes [keyword], also accepting its identifier spelling when it is a soft keyword.
 *
 * Kotlin may remap soft keywords back to identifiers during lookahead. On a match, this restores
 * the keyword's token type before consuming it. Escaped identifiers never match the spelling.
 * A mismatch leaves the builder unchanged.
 */
public fun PsiBuilder.consumeKeyword(keyword: KtKeywordToken): Boolean {
    if (tokenType != keyword && !(keyword.isSoft && tokenType == KtTokens.IDENTIFIER && tokenText == keyword.value)) {
        return false
    }
    remapCurrentToken(keyword)
    advanceLexer()
    return true
}

/**
 * Replaces non-overlapping source ranges and reparses the result without modifying this file.
 *
 * Use parsed PSI ranges for keywords, modifiers, expressions or operators, not raw text matches.
 * Ranges refer to UTF-16 offsets in this file and may be supplied in any order. Replacements may
 * change length; replace removed tokens with spaces when original offsets must be preserved.
 * The returned file preserves virtual-file identity, original-file provenance and user data for
 * incremental compilation and common-source grouping. An empty collection returns this file.
 *
 * @param replacements original source ranges paired with their replacement text.
 * @return a separate reparsed Kotlin file, or this file if there are no replacements.
 * @throws IllegalArgumentException if ranges overlap or lie outside this file.
 */
@ExperimentalKcmlApi
public fun KtFile.replaceSyntax(replacements: Collection<Pair<TextRange, String>>): KtFile {
    if (replacements.isEmpty()) return this
    val sorted = replacements.sortedBy { it.first.startOffset }
    var previousEnd = 0
    for ([range, _] in sorted) {
        require(range.startOffset >= previousEnd && range.endOffset <= textLength) {
            "Syntax replacement ranges must not overlap and must lie within the source file"
        }
        previousEnd = range.endOffset
    }
    val text = StringBuilder(text)
    for ([range, replacement] in sorted.asReversed()) {
        text.replace(range.startOffset, range.endOffset, replacement)
    }
    val contents = text.toString()
    val view = object : SingleRootFileViewProvider(PsiManager.getInstance(project), virtualFile, true) {
        override fun getContents(): CharSequence = contents
    }
    return (checkNotNull(view.getPsi(KotlinLanguage.INSTANCE)) as KtFile).also {
        copyUserDataTo(it)
        it.originalFile = originalFile
    }
}