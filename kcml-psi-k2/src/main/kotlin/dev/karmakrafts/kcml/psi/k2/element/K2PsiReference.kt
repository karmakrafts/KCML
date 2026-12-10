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

import dev.karmakrafts.kcml.api.psi.PsiTextRange
import dev.karmakrafts.kcml.api.psi.element.PsiElement
import dev.karmakrafts.kcml.api.psi.element.PsiReference
import org.jetbrains.kotlin.com.intellij.psi.PsiReference as IjPsiReference

internal class K2PsiReference(private val delegate: IjPsiReference) : PsiReference {
    override val element: PsiElement get() = delegate.element.asKcmlPsiElement()
    override val rangeInElement: PsiTextRange get() = delegate.rangeInElement.asKcmlRange()
    override val canonicalText: String get() = delegate.canonicalText
    override fun resolve(): PsiElement? = delegate.resolve()?.asKcmlPsiElement()
}