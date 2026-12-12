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

import dev.karmakrafts.kcml.api.psi.PsiFactory
import dev.karmakrafts.kcml.api.psi.PsiLexer
import dev.karmakrafts.kcml.api.psi.element.PsiDeclaration
import dev.karmakrafts.kcml.api.psi.element.PsiElementType
import dev.karmakrafts.kcml.api.psi.element.PsiExpression
import dev.karmakrafts.kcml.api.psi.element.PsiFile
import dev.karmakrafts.kcml.api.psi.element.PsiKeywordType
import dev.karmakrafts.kcml.api.psi.element.PsiSingleValueTokenType
import dev.karmakrafts.kcml.psi.k2.element.K2PsiElementType
import dev.karmakrafts.kcml.psi.k2.element.K2PsiExpression
import dev.karmakrafts.kcml.psi.k2.element.K2PsiSingleValueTokenType
import dev.karmakrafts.kcml.psi.k2.element.asK2PsiElement
import dev.karmakrafts.kcml.psi.k2.element.asKcmlPsiDeclaration
import dev.karmakrafts.kcml.psi.k2.element.asKcmlPsiElementType
import dev.karmakrafts.kcml.psi.k2.element.asKcmlPsiFile
import org.jetbrains.kotlin.com.intellij.openapi.project.Project
import org.jetbrains.kotlin.com.intellij.psi.PsiManager
import org.jetbrains.kotlin.com.intellij.psi.SingleRootFileViewProvider
import org.jetbrains.kotlin.com.intellij.psi.tree.IElementType
import org.jetbrains.kotlin.idea.KotlinLanguage
import org.jetbrains.kotlin.lexer.KotlinLexer
import org.jetbrains.kotlin.lexer.KtKeywordToken
import org.jetbrains.kotlin.lexer.KtSingleValueToken
import org.jetbrains.kotlin.lexer.KtToken
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtDeclaration
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtPsiFactory
import java.lang.reflect.Modifier
import java.util.concurrent.atomic.AtomicInteger

internal class K2PsiFactory(private val project: Project?) : PsiFactory {
    private companion object {
        val lastId = AtomicInteger(
            KtTokens::class.java.fields.asSequence()
            .filter {
                Modifier.isStatic(it.modifiers) && it.type == Int::class.javaPrimitiveType && it.name.endsWith("_Id")
            }
            .maxOf { it.getInt(null) })
    }

    private val delegate by lazy { KtPsiFactory(checkNotNull(project) { "This syntax callback has no PSI project" }) }

    override fun createFile(name: String, text: String): PsiFile = delegate.createFile(name, text).asKcmlPsiFile()

    override fun createExpression(text: String): PsiExpression = K2PsiExpression(delegate.createExpression(text))

    override fun createDeclaration(text: String): PsiDeclaration =
        delegate.createDeclaration<KtDeclaration>(text).asKcmlPsiDeclaration()

    override fun reparse(file: PsiFile, text: String): PsiFile {
        val source = file.asK2PsiElement()
        require(source is KtFile && (project == null || source.project === project)) {
            "Expected a Kotlin file from this project"
        }
        val originalVirtualFile = source.viewProvider.virtualFile
        val view =
            object : SingleRootFileViewProvider(PsiManager.getInstance(source.project), originalVirtualFile, true) {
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

    private fun allocateId(debugName: String, spelling: String? = null): Int {
        require(debugName.isNotBlank()) { "Debug name must be specified for token" }
        require(spelling == null || spelling.isNotEmpty() && spelling.none(Char::isWhitespace)) {
            "Token spelling must be non-empty and contain no whitespace"
        }
        return lastId.updateAndGet { current ->
            check(current < Int.MAX_VALUE) { "Syntax token ID space exhausted" }
            current + 1
        }
    }

    override fun createToken(debugName: String): PsiElementType =
        KtToken(debugName, allocateId(debugName)).asKcmlPsiElementType()

    override fun createSingleValueToken(debugName: String, spelling: String): PsiSingleValueTokenType =
        K2PsiSingleValueTokenType(KtSingleValueToken(debugName, spelling, allocateId(debugName, spelling)))

    override fun createKeyword(debugName: String, spelling: String, isSoft: Boolean): PsiKeywordType {
        require(!isSoft || debugName == spelling) { "A soft keyword's debug name must match its spelling" }
        val id = allocateId(debugName, spelling)
        return (if (isSoft) KtKeywordToken.softKeyword(spelling, id)
        else KtKeywordToken.keyword(debugName, spelling, id)).asKcmlPsiElementType()
    }
}