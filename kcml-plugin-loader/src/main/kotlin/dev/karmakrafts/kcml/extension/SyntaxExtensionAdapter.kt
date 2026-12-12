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

package dev.karmakrafts.kcml.extension

import dev.karmakrafts.kcml.api.ExperimentalKcmlApi
import dev.karmakrafts.kcml.api.InternalKcmlApi
import dev.karmakrafts.kcml.api.extension.syntax.Completion
import dev.karmakrafts.kcml.api.extension.syntax.GrammarRule
import dev.karmakrafts.kcml.api.extension.syntax.Highlighting
import dev.karmakrafts.kcml.api.extension.syntax.Inspection
import dev.karmakrafts.kcml.api.extension.syntax.InspectionRule
import dev.karmakrafts.kcml.api.extension.syntax.ParsingContext
import dev.karmakrafts.kcml.api.extension.syntax.SyntaxExtension
import dev.karmakrafts.kcml.api.frontend.SyntaxFrontend
import dev.karmakrafts.kcml.api.psi.PsiBuilder
import dev.karmakrafts.kcml.psi.k2.K2PsiApi
import dev.karmakrafts.kcml.psi.k2.asK2Lexer
import dev.karmakrafts.kcml.psi.k2.asKcmlPsiBuilder
import dev.karmakrafts.kcml.psi.k2.asKcmlPsiLexer
import dev.karmakrafts.kcml.psi.k2.element.asK2PsiFile
import dev.karmakrafts.kcml.psi.k2.element.asKcmlPsiFile
import org.jetbrains.kotlin.com.intellij.lexer.Lexer
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.com.intellij.lang.PsiBuilder as K2Builder

@InternalKcmlApi
@OptIn(ExperimentalKcmlApi::class)
class SyntaxExtensionAdapter( // @formatter:off
    private val extensions: List<Pair<String, SyntaxExtension>>,
    frontendFactory: (String) -> SyntaxFrontend
) { // @formatter:on
    init {
        K2PsiApi.initialize()
    }
    // @formatter:off
    private val frontends: Map<String, SyntaxFrontend> = extensions.map { ext -> ext.first }
        .distinct()
        .associateWith(frontendFactory)
    // @formatter:on

    val extensionIds: List<String> = extensions.map { [pluginId, extension] -> "$pluginId:${extension.id}" }

    fun createLexer(delegate: Lexer): Lexer = extensions.fold(delegate.asKcmlPsiLexer()) { lexer, [pluginId, extension] ->
        extension.createLexer(lexer, frontends.getValue(pluginId))
    }.asK2Lexer()

    fun highlight(file: KtFile): List<Highlighting> = K2PsiApi.withProject(file.project) {
        val original = file.asKcmlPsiFile()
        extensions.flatMap { [pluginId, extension] -> extension.highlight(original, frontends.getValue(pluginId)) }
    }

    fun complete(file: KtFile, offset: Int, smart: Boolean): List<Completion>? = K2PsiApi.withProject(file.project) {
        val original = file.asKcmlPsiFile()
        for ([pluginId, extension] in extensions.asReversed()) {
            val result = extension.complete(original, offset, smart, frontends.getValue(pluginId))
            if (result != null) return@withProject result
        }
        null
    }

    fun inspect(file: KtFile): List<Inspection> = K2PsiApi.withProject(file.project) {
        val original = file.asKcmlPsiFile()
        extensions.flatMap { [pluginId, extension] -> extension.inspect(original, frontends.getValue(pluginId)) }
    }

    fun inspectionRules(file: KtFile): List<InspectionRule> = K2PsiApi.withProject(file.project) {
        val original = file.asKcmlPsiFile()
        extensions.asReversed().flatMap { [pluginId, extension] ->
            extension.inspectionRules(original, frontends.getValue(pluginId))
        }
    }

    fun parse(delegate: K2Builder, rule: GrammarRule, parseKotlin: (GrammarRule) -> Boolean): Boolean {
        val builder = delegate.asKcmlPsiBuilder()
        if (builder.eof()) return false
        for ([pluginId, extension] in extensions) {
            val marker = builder.mark()
            val offset = builder.currentOffset
            val context = object : ParsingContext {
                override val builder: PsiBuilder = builder
                override val rule: GrammarRule = rule
                override fun parse(rule: GrammarRule): Boolean = parseKotlin(rule)
            }
            if (!extension.parse(context, frontends.getValue(pluginId))) {
                marker.rollbackTo()
                continue
            }
            check(builder.currentOffset > offset) {
                "Syntax extension '$pluginId:${extension.id}' claimed $rule without consuming a token"
            }
            marker.drop()
            return true
        }
        return false
    }

    fun lower(file: KtFile): KtFile = extensions.fold(file) { current, [pluginId, extension] ->
        val result = K2PsiApi.withProject(current.project) {
            extension.lower(current.asKcmlPsiFile(), frontends.getValue(pluginId))
        }
        result.asK2PsiFile().also { lowered ->
            if (lowered !== current) {
                lowered.originalFile = file.originalFile
            }
        }
    }
}