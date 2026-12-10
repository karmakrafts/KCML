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

import dev.karmakrafts.kcml.api.psi.element.PsiDeclaration
import org.jetbrains.kotlin.psi.KtDeclaration
import org.jetbrains.kotlin.com.intellij.psi.PsiNamedElement as IjPsiNamedElement

internal fun KtDeclaration.asKcmlPsiDeclaration(): PsiDeclaration =
    if (this is IjPsiNamedElement) K2PsiNamedDeclaration(this) else K2Declaration(this)

private class K2Declaration(declaration: KtDeclaration) : K2Element(declaration), PsiDeclaration

private class K2PsiNamedDeclaration(declaration: IjPsiNamedElement) : K2PsiNamedElement(declaration), PsiDeclaration