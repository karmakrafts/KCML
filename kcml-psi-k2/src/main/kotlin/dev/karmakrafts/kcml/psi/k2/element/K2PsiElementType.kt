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

package dev.karmakrafts.kcml.psi.k2.element

import dev.karmakrafts.kcml.api.psi.element.PsiElementType
import dev.karmakrafts.kcml.api.psi.element.PsiKeywordType
import dev.karmakrafts.kcml.api.psi.element.PsiSingleValueTokenType
import org.jetbrains.kotlin.com.intellij.psi.tree.IElementType
import org.jetbrains.kotlin.lexer.KtKeywordToken
import org.jetbrains.kotlin.lexer.KtSingleValueToken

internal open class K2PsiElementType(internal val delegate: IElementType) : PsiElementType {
    @Suppress("UnstableApiUsage") // We need debugName
    override val debugName: String get() = delegate.debugName

    final override fun equals(other: Any?): Boolean = other is K2PsiElementType && delegate === other.delegate

    final override fun hashCode(): Int = System.identityHashCode(delegate)
}

internal open class K2PsiSingleValueTokenType(private val token: KtSingleValueToken) : K2PsiElementType(token), PsiSingleValueTokenType {
    override val spelling: String get() = token.value
}

internal class K2PsiKeywordType(private val keyword: KtKeywordToken) : K2PsiSingleValueTokenType(keyword), PsiKeywordType {
    override val isSoft: Boolean get() = keyword.isSoft
}