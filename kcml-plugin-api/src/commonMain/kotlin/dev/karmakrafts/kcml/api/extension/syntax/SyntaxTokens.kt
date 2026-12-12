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

import dev.karmakrafts.kcml.api.psi.PsiFactory
import dev.karmakrafts.kcml.api.psi.element.PsiElementType
import dev.karmakrafts.kcml.api.psi.element.PsiKeywordType
import dev.karmakrafts.kcml.api.psi.element.PsiSingleValueTokenType

/**
 * Creates distinct syntax tokens using the active host PSI [factory].
 * Create each token once and reuse it, comparing with `==` rather than by debug name.
 */
public class SyntaxTokens(private val factory: PsiFactory) {
    /** Creates a plain token. */
    public fun token(debugName: String): PsiElementType = factory.createToken(debugName)

    /** Creates a token with a fixed [value] spelling. */
    public fun singleValue(debugName: String, value: String): PsiSingleValueTokenType =
        factory.createSingleValueToken(debugName, value)

    /** Creates a hard keyword whose debug name equals [value]. */
    public fun keyword(value: String): PsiKeywordType = keyword(value, value)

    /** Creates a hard keyword spelled [value] with the given [debugName]. */
    public fun keyword(debugName: String, value: String): PsiKeywordType = factory.createKeyword(debugName, value)

    /** Creates a soft keyword spelled [value]. */
    public fun softKeyword(value: String): PsiKeywordType = factory.createKeyword(value, value, isSoft = true)
}
