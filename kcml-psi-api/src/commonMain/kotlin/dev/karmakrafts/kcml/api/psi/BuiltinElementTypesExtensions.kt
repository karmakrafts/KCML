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

@file:kotlin.jvm.JvmName("BuiltinElementTypesKt")

package dev.karmakrafts.kcml.api.psi

import dev.karmakrafts.kcml.api.psi.element.PsiKeywordType

/**
 * Consumes [keyword] when it is already recognized or appears as an identifier with the exact soft keyword spelling.
 * Remaps a matching identifier before advancing; leaves the builder unchanged on a mismatch.
 */
public fun BuiltinElementTypes.consumeKeyword(builder: PsiBuilder, keyword: PsiKeywordType): Boolean {
    val current = builder.tokenType
    if (current != keyword) {
        if (!keyword.isSoft || current != identifier || builder.tokenText != keyword.spelling) return false
        builder.remapCurrentToken(keyword)
    }
    builder.advanceLexer()
    return true
}
