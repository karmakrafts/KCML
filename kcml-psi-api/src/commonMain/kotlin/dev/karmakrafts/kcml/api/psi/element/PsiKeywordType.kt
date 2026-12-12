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

package dev.karmakrafts.kcml.api.psi.element

/** A token type with a single, fixed source spelling. */
public interface PsiSingleValueTokenType : PsiElementType {
    /** The exact source spelling of the token. */
    public val spelling: String
}

/** A keyword token type with its Kotlin spelling and contextual status. */
public interface PsiKeywordType : PsiSingleValueTokenType {

    /** Whether the keyword can also be lexed as an identifier. */
    public val isSoft: Boolean
}