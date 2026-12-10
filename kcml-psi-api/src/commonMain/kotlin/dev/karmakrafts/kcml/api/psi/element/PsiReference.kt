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

import dev.karmakrafts.kcml.api.psi.PsiTextRange

/** A reference reported by the host. Resolution may be unavailable in a syntax-only host. */
public interface PsiReference {
    /** The source element that contains the reference, not its target. */
    public val element: PsiElement

    /** The reference's range relative to the start of [element]'s text. */
    public val rangeInElement: PsiTextRange

    /** The host's canonical text for this reference, which may differ from its source spelling. */
    public val canonicalText: String

    /** Returns the single resolved target, or `null` if there is no unique target. */
    public fun resolve(): PsiElement?
}