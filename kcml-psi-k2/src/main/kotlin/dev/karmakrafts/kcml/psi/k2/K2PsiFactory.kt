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

package dev.karmakrafts.kcml.psi.k2

import dev.karmakrafts.kcml.api.psi.BuiltinElementTypes
import dev.karmakrafts.kcml.api.psi.PsiFactory
import dev.karmakrafts.kcml.api.psi.PsiLexer
import dev.karmakrafts.kcml.api.psi.element.PsiDeclaration
import dev.karmakrafts.kcml.api.psi.element.PsiElementType
import dev.karmakrafts.kcml.api.psi.element.PsiExpression
import dev.karmakrafts.kcml.api.psi.element.PsiFile
import dev.karmakrafts.kcml.psi.k2.element.K2PsiElementType
import dev.karmakrafts.kcml.psi.k2.element.K2PsiExpression
import dev.karmakrafts.kcml.psi.k2.element.asK2PsiElement
import dev.karmakrafts.kcml.psi.k2.element.asKcmlPsiDeclaration
import dev.karmakrafts.kcml.psi.k2.element.asKcmlPsiFile
import org.jetbrains.kotlin.com.intellij.openapi.project.Project
import org.jetbrains.kotlin.com.intellij.psi.PsiManager
import org.jetbrains.kotlin.com.intellij.psi.SingleRootFileViewProvider
import org.jetbrains.kotlin.com.intellij.psi.tree.IElementType
import org.jetbrains.kotlin.idea.KotlinLanguage
import org.jetbrains.kotlin.lexer.KotlinLexer
import org.jetbrains.kotlin.psi.KtDeclaration
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtPsiFactory

internal class K2PsiFactory(private val project: Project) : PsiFactory {
    private val delegate = KtPsiFactory(project)
    override val kotlinTypes: BuiltinElementTypes get() = K2BuiltinElementTypes

    override fun createFile(name: String, text: String): PsiFile = delegate.createFile(name, text).asKcmlPsiFile()

    override fun createExpression(text: String): PsiExpression = K2PsiExpression(delegate.createExpression(text))

    override fun createDeclaration(text: String): PsiDeclaration =
        delegate.createDeclaration<KtDeclaration>(text).asKcmlPsiDeclaration()

    override fun reparse(file: PsiFile, text: String): PsiFile {
        val source = file.asK2PsiElement()
        require(source is KtFile && source.project === project) { "Expected a Kotlin file from this project" }
        val originalVirtualFile = source.viewProvider.virtualFile
        val view = object : SingleRootFileViewProvider(PsiManager.getInstance(project), originalVirtualFile, true) {
            override fun getContents(): CharSequence = text
        }
        val parsed =
            checkNotNull(view.getPsi(KotlinLanguage.INSTANCE) as? KtFile) { "Could not reparse ${source.name}" }
        source.copyUserDataTo(parsed)
        parsed.originalFile = source.originalFile
        return parsed.asKcmlPsiFile()
    }

    override fun createLexer(): PsiLexer = K2PsiLexer(KotlinLexer())

    override fun createElementType(debugName: String): PsiElementType {
        require(debugName.isNotBlank()) { "Expected a non-blank element type name" }
        return K2PsiElementType(IElementType(debugName, KotlinLanguage.INSTANCE))
    }
}