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
import dev.karmakrafts.kcml.api.psi.element.PsiElementType
import dev.karmakrafts.kcml.api.psi.element.PsiFile
import dev.karmakrafts.kcml.api.psi.element.PsiReference
import org.jetbrains.kotlin.com.intellij.openapi.util.TextRange
import org.jetbrains.kotlin.com.intellij.psi.PsiElement as IjPsiElement

internal fun TextRange.asKcmlRange(): PsiTextRange = PsiTextRange(startOffset, endOffset)

internal open class K2Element(internal val delegate: IjPsiElement) : PsiElement {
    override val type: PsiElementType? get() = delegate.node?.elementType?.asKcmlPsiElementType()
    override val text: String get() = delegate.text.orEmpty()
    override val textRange: PsiTextRange? get() = delegate.textRange?.asKcmlRange()
    override val parent: PsiElement? get() = delegate.parent?.asKcmlPsiElement()
    override val firstChild: PsiElement? get() = delegate.firstChild?.asKcmlPsiElement()
    override val lastChild: PsiElement? get() = delegate.lastChild?.asKcmlPsiElement()
    override val nextSibling: PsiElement? get() = delegate.nextSibling?.asKcmlPsiElement()
    override val previousSibling: PsiElement? get() = delegate.prevSibling?.asKcmlPsiElement()
    override val containingFile: PsiFile? get() = delegate.containingFile?.asKcmlPsiFile()
    override val isValid: Boolean get() = delegate.isValid
    override val isWritable: Boolean get() = delegate.isWritable
    override val references: List<PsiReference> get() = delegate.references.map(::K2PsiReference)

    override fun findElementAt(offset: Int): PsiElement? =
        if (offset < 0 || offset >= delegate.textLength) null else delegate.findElementAt(offset)?.asKcmlPsiElement()

    override fun copy(): PsiElement = delegate.copy().asKcmlPsiElement()
    override fun replace(replacement: PsiElement): PsiElement =
        delegate.replace(replacement.asK2PsiElement()).asKcmlPsiElement()

    override fun delete(): Unit = delegate.delete()

    final override fun equals(other: Any?): Boolean = other is K2Element && delegate === other.delegate
    final override fun hashCode(): Int = System.identityHashCode(delegate)
}