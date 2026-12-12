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

import dev.karmakrafts.kcml.api.psi.element.PsiElement
import dev.karmakrafts.kcml.api.psi.element.PsiFile
import org.jetbrains.kotlin.psi.KtDeclaration
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.com.intellij.psi.PsiComment as IjPsiComment
import org.jetbrains.kotlin.com.intellij.psi.PsiElement as IjPsiElement
import org.jetbrains.kotlin.com.intellij.psi.PsiErrorElement as IjPsiErrorElement
import org.jetbrains.kotlin.com.intellij.psi.PsiFile as IjPsiFile
import org.jetbrains.kotlin.com.intellij.psi.PsiNamedElement as IjPsiNamedElement
import org.jetbrains.kotlin.com.intellij.psi.PsiWhiteSpace as IjPsiWhiteSpace

/** Wraps compiler PSI without copying it. Wrappers compare equal when they wrap the same node. */
fun IjPsiElement.asKcmlPsiElement(): PsiElement = when (this) {
    is IjPsiFile -> asKcmlPsiFile()
    is IjPsiErrorElement -> K2PsiErrorElement(this)
    is IjPsiComment -> K2PsiComment(this)
    is IjPsiWhiteSpace -> K2PsiWhiteSpace(this)
    is KtDeclaration -> asKcmlPsiDeclaration()
    is KtExpression -> K2PsiExpression(this)
    is IjPsiNamedElement -> K2PsiNamedElement(this)
    else -> K2Element(this)
}

/** Wraps a compiler PSI file without copying it. */
fun IjPsiFile.asKcmlPsiFile(): PsiFile = K2PsiFile(this)

/** Returns the underlying compiler PSI element; rejects elements from other providers. */
fun PsiElement.asK2PsiElement(): IjPsiElement {
    require(this is K2Element) { "Expected an element backed by K2 PSI" }
    return delegate
}

/** Returns the underlying compiler Kotlin file; rejects non-Kotlin or foreign files. */
fun PsiFile.asK2PsiFile(): KtFile =
    requireNotNull(asK2PsiElement() as? KtFile) { "Expected a Kotlin file backed by K2 PSI" }
