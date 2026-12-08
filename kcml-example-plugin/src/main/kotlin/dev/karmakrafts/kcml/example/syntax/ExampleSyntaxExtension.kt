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

package dev.karmakrafts.kcml.example.syntax

import dev.karmakrafts.kcml.api.ExperimentalKcmlApi
import dev.karmakrafts.kcml.api.extension.AbstractExtension
import dev.karmakrafts.kcml.api.extension.ExtensionId
import dev.karmakrafts.kcml.api.extension.syntax.GrammarRule
import dev.karmakrafts.kcml.api.extension.syntax.Highlighting
import dev.karmakrafts.kcml.api.extension.syntax.ParsingContext
import dev.karmakrafts.kcml.api.extension.syntax.SyntaxExtension
import dev.karmakrafts.kcml.api.extension.syntax.SyntaxTokens
import dev.karmakrafts.kcml.api.extension.syntax.consumeKeyword
import dev.karmakrafts.kcml.api.extension.syntax.parseWithPrefix
import dev.karmakrafts.kcml.api.extension.syntax.replaceSyntax
import dev.karmakrafts.kcml.api.frontend.SyntaxFrontend
import dev.karmakrafts.kcml.api.target.IdeCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import org.jetbrains.kotlin.KtNodeTypes
import org.jetbrains.kotlin.com.intellij.lexer.DelegateLexer
import org.jetbrains.kotlin.com.intellij.lexer.Lexer
import org.jetbrains.kotlin.com.intellij.psi.tree.IElementType
import org.jetbrains.kotlin.com.intellij.psi.util.PsiTreeUtil
import org.jetbrains.kotlin.lexer.KtKeywordToken
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtModifierList
import org.jetbrains.kotlin.psi.KtNamedFunction

/**
 * Reserves `fn` as an alias for `fun` and `magic` as an integer expression with the value 42.
 * Recognizes `modifier` as a no-op modifier on variables and properties.
 * Backtick-escaped identifiers remain ordinary Kotlin identifiers.
 */
@OptIn(ExperimentalKcmlApi::class)
@ExtensionId("syntax_example")
internal class ExampleSyntaxExtension : AbstractExtension(), SyntaxExtension {
    private companion object {
        val MODIFIER_KEYWORD: KtKeywordToken = SyntaxTokens.softKeyword("modifier")
    }

    override fun createLexer(delegate: Lexer, frontend: SyntaxFrontend): Lexer = object : DelegateLexer(delegate) {
        override fun getTokenType(): IElementType? =
            if (delegate.tokenType == KtTokens.IDENTIFIER) when (delegate.tokenText) {
                "fn" -> KtTokens.FUN_KEYWORD
                "modifier" -> MODIFIER_KEYWORD
                else -> delegate.tokenType
            }
            else delegate.tokenType
    }

    override fun parse(context: ParsingContext, frontend: SyntaxFrontend): Boolean {
        if (context.rule == GrammarRule.TOP_LEVEL_DECLARATION || context.rule == GrammarRule.MEMBER_DECLARATION ||
            context.rule == GrammarRule.LOCAL_DECLARATION || context.rule == GrammarRule.STATEMENT
        ) {
            return context.parseWithPrefix(KtNodeTypes.MODIFIER_LIST) {
                var hasModifier = false
                while (true) {
                    if (consumeKeyword(MODIFIER_KEYWORD)) hasModifier = true
                    else if (KtTokens.MODIFIER_KEYWORDS_ARRAY.none { consumeKeyword(it) }) break
                }
                hasModifier && (tokenType == KtTokens.VAL_KEYWORD || tokenType == KtTokens.VAR_KEYWORD)
            }
        }
        if (context.rule != GrammarRule.EXPRESSION) return false
        val builder = context.builder
        if (builder.tokenType != KtTokens.IDENTIFIER || builder.tokenText != "magic") return false
        val marker = builder.mark()
        builder.advanceLexer()
        marker.done(KtNodeTypes.INTEGER_CONSTANT)
        return true
    }

    @OnlyOn(IdeCompileTarget::class)
    override fun highlight(file: KtFile, frontend: SyntaxFrontend): List<Highlighting> = buildList {
        for (function in PsiTreeUtil.collectElementsOfType(file, KtNamedFunction::class.java)) {
            val keyword = function.funKeyword ?: continue
            if (keyword.text == "fn") add(Highlighting(keyword.textRange, "KOTLIN_KEYWORD"))
        }
        for (constant in PsiTreeUtil.collectElementsOfType(file, KtConstantExpression::class.java)) {
            if (constant.text == "magic") add(Highlighting(constant.textRange, "KOTLIN_NUMBER"))
        }
        for (keyword in PsiTreeUtil.collectElements(file) {
            it.node.elementType == MODIFIER_KEYWORD && it.parent is KtModifierList
        }) {
            add(Highlighting(keyword.textRange, "KOTLIN_KEYWORD"))
        }
    }

    override fun lower(file: KtFile, frontend: SyntaxFrontend): KtFile {
        val replacements = buildList {
            for (function in PsiTreeUtil.collectElementsOfType(file, KtNamedFunction::class.java)) {
                val keyword = function.funKeyword ?: continue
                if (keyword.text == "fn") add(keyword.textRange to "fun")
            }
            for (constant in PsiTreeUtil.collectElementsOfType(file, KtConstantExpression::class.java)) {
                if (constant.text == "magic") add(constant.textRange to "42")
            }
            for (keyword in PsiTreeUtil.collectElements(file) {
                it.node.elementType == MODIFIER_KEYWORD && it.parent is KtModifierList
            }) {
                add(keyword.textRange to " ".repeat(keyword.textLength))
            }
        }
        return file.replaceSyntax(replacements)
    }
}