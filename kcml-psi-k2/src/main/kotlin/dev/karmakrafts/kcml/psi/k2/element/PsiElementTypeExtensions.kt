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
import org.jetbrains.kotlin.com.intellij.psi.tree.IElementType
import org.jetbrains.kotlin.lexer.KtKeywordToken
import org.jetbrains.kotlin.lexer.KtSingleValueToken

/**
 * Adapts this K2 element type to the common PSI API, preserving its native identity.
 */
fun IElementType.asKcmlPsiElementType(): PsiElementType = when (this) {
    is KtKeywordToken -> asKcmlPsiElementType()
    is KtSingleValueToken -> K2PsiSingleValueTokenType(this)
    else -> K2PsiElementType(this)
}

/** Adapts this K2 keyword type, including its spelling and soft-keyword status. */
fun KtKeywordToken.asKcmlPsiElementType(): PsiKeywordType = K2PsiKeywordType(this)

internal fun PsiElementType.requireK2Type(): IElementType {
    require(this is K2PsiElementType) { "Expected a K2 PSI element type, got $debugName" }
    return delegate
}