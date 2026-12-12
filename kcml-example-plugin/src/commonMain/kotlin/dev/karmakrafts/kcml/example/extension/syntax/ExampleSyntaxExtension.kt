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

package dev.karmakrafts.kcml.example.extension.syntax

import dev.karmakrafts.kcml.api.ExperimentalKcmlApi
import dev.karmakrafts.kcml.api.extension.ExtensionId
import dev.karmakrafts.kcml.api.extension.syntax.GrammarRule
import dev.karmakrafts.kcml.api.extension.syntax.Highlighting
import dev.karmakrafts.kcml.api.extension.syntax.ParsingContext
import dev.karmakrafts.kcml.api.extension.syntax.SyntaxExtension
import dev.karmakrafts.kcml.api.extension.syntax.SyntaxTokens
import dev.karmakrafts.kcml.api.extension.syntax.parseWithPrefix
import dev.karmakrafts.kcml.api.frontend.SyntaxFrontend
import dev.karmakrafts.kcml.api.psi.BuiltinElementTypes
import dev.karmakrafts.kcml.api.psi.PsiApi
import dev.karmakrafts.kcml.api.psi.PsiLexer
import dev.karmakrafts.kcml.api.psi.consumeKeyword
import dev.karmakrafts.kcml.api.psi.element.PsiElement
import dev.karmakrafts.kcml.api.psi.element.PsiElementType
import dev.karmakrafts.kcml.api.psi.element.PsiFile
import dev.karmakrafts.kcml.api.psi.element.PsiKeywordType
import dev.karmakrafts.kcml.api.psi.element.descendants
import dev.karmakrafts.kcml.api.psi.replaceSyntax
import dev.karmakrafts.kcml.api.psi.tokenText
import dev.karmakrafts.kcml.api.target.IdeCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi

/**
 * Reserves `fn` as an alias for `fun` and `magic` as an integer expression with the value 42.
 * Recognizes `modifier` as a no-op modifier on variables and properties.
 * Backtick-escaped identifiers remain ordinary Kotlin identifiers.
 */
@OptIn(ExperimentalKcmlApi::class)
@ExtensionId("syntax_example")
internal class ExampleSyntaxExtension : SyntaxExtension {
    private val modifiers = SyntaxTokenCache()

    private fun modifierKeyword(): PsiKeywordType =
        modifiers.getOrPut(PsiApi.builtinElementTypes) { SyntaxTokens(PsiApi.factory).softKeyword("modifier") }

    override fun createLexer(delegate: PsiLexer, frontend: SyntaxFrontend): PsiLexer {
        val types = PsiApi.builtinElementTypes
        val modifier = modifierKeyword()
        return object : PsiLexer by delegate {
            override val tokenType: PsiElementType?
                get() = if (delegate.tokenType == types.identifier) when (delegate.tokenText) {
                    "fn" -> types.funKeyword
                    "modifier" -> modifier
                    else -> delegate.tokenType
                }
                else delegate.tokenType
        }
    }

    override fun parse(context: ParsingContext, frontend: SyntaxFrontend): Boolean {
        val types = PsiApi.builtinElementTypes
        if (context.rule == GrammarRule.TOP_LEVEL_DECLARATION || context.rule == GrammarRule.MEMBER_DECLARATION || context.rule == GrammarRule.LOCAL_DECLARATION || context.rule == GrammarRule.STATEMENT) {
            return context.parseWithPrefix(types.modifierList) {
                var hasModifier = false
                while (true) {
                    if (types.consumeKeyword(this, modifierKeyword())) hasModifier = true
                    else if (types.modifierKeywords.none { types.consumeKeyword(this, it) }) break
                }
                hasModifier && (tokenType == types.valKeyword || tokenType == types.varKeyword)
            }
        }
        if (context.rule != GrammarRule.EXPRESSION) return false
        val builder = context.builder
        if (builder.tokenType != types.identifier || builder.tokenText != "magic") return false
        val marker = builder.mark()
        builder.advanceLexer()
        marker.done(types.integerConstant)
        return true
    }

    private fun customSyntax(file: PsiFile): Sequence<Pair<PsiElement, String>> {
        val types = PsiApi.builtinElementTypes
        val modifier = modifierKeyword()
        return file.descendants().mapNotNull { element ->
            when (element.type) {
                types.funKeyword if element.parent?.type == types.function && element.text == "fn" -> element to "fun"
                types.integerConstant if element.text == "magic" -> element to "42"
                modifier if element.parent?.type == types.modifierList -> element to " ".repeat(element.text.length)
                else -> null
            }
        }
    }

    @OnlyOn(IdeCompileTarget::class)
    override fun highlight(file: PsiFile, frontend: SyntaxFrontend): List<Highlighting> =
        customSyntax(file).mapNotNull { [element, replacement] ->
            val range = element.textRange ?: return@mapNotNull null
            Highlighting(range, if (replacement == "42") "KOTLIN_NUMBER" else "KOTLIN_KEYWORD")
        }.toList()

    override fun lower(file: PsiFile, frontend: SyntaxFrontend): PsiFile = PsiApi.factory.replaceSyntax(
        file, customSyntax(file).mapNotNull { [element, replacement] ->
            element.textRange?.let { it to replacement }
        }.toList()
    )
}

@OptIn(ExperimentalAtomicApi::class)
private class SyntaxTokenCache {
    private val tokens = AtomicReference<Map<BuiltinElementTypes, Lazy<PsiKeywordType>>>(emptyMap())

    fun getOrPut(types: BuiltinElementTypes, create: () -> PsiKeywordType): PsiKeywordType {
        val token = lazy(create)
        while (true) {
            val current = tokens.load()
            current[types]?.let { return it.value }
            if (tokens.compareAndSet(current, current + (types to token))) return token.value
        }
    }
}
