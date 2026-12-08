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

package dev.karmakrafts.kcml.api.extension.syntax

import dev.karmakrafts.kcml.api.ExperimentalKcmlApi
import org.jetbrains.kotlin.CoreEnvironmentDeprecation
import org.jetbrains.kotlin.KtNodeTypes
import org.jetbrains.kotlin.cli.extensionsStorage
import org.jetbrains.kotlin.cli.jvm.compiler.EnvironmentConfigFiles
import org.jetbrains.kotlin.cli.jvm.compiler.KotlinCoreEnvironment
import org.jetbrains.kotlin.cli.jvm.compiler.setupIdeaStandaloneExecution
import org.jetbrains.kotlin.com.intellij.lang.PsiBuilder
import org.jetbrains.kotlin.com.intellij.lang.PsiBuilderFactory
import org.jetbrains.kotlin.com.intellij.openapi.Disposable
import org.jetbrains.kotlin.com.intellij.openapi.application.ApplicationManager
import org.jetbrains.kotlin.com.intellij.openapi.util.Disposer
import org.jetbrains.kotlin.com.intellij.openapi.util.Key
import org.jetbrains.kotlin.com.intellij.openapi.util.TextRange
import org.jetbrains.kotlin.com.intellij.psi.TokenType
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar.ExtensionStorage
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.CompilerConfiguration.Internals
import org.jetbrains.kotlin.lexer.KotlinLexer
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.parsing.KotlinParserDefinition
import org.jetbrains.kotlin.parsing.KotlinParsing
import org.jetbrains.kotlin.parsing.SemanticWhitespaceAwarePsiBuilder
import org.jetbrains.kotlin.parsing.SemanticWhitespaceAwarePsiBuilderImpl
import org.jetbrains.kotlin.psi.KtPsiFactory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.test.fail

@OptIn(ExperimentalKcmlApi::class, CoreEnvironmentDeprecation::class, ExperimentalCompilerApi::class, Internals::class)
class ParserUtilsTest {
    private lateinit var disposable: Disposable
    private lateinit var environment: KotlinCoreEnvironment

    @BeforeTest
    fun setUp() {
        disposable = Disposer.newDisposable()
        setupIdeaStandaloneExecution()
        environment = KotlinCoreEnvironment.createForProduction(
            disposable,
            CompilerConfiguration().apply { extensionsStorage = ExtensionStorage() },
            EnvironmentConfigFiles.JVM_CONFIG_FILES
        )
    }

    @AfterTest
    fun tearDown() {
        ApplicationManager.getApplication().runWriteAction { Disposer.dispose(disposable) }
    }

    private fun builder(text: String): PsiBuilder = PsiBuilderFactory.getInstance().createBuilder(
        KotlinParserDefinition(), KotlinLexer(), text
    )

    private fun context(builder: PsiBuilder, parse: (() -> Boolean)? = null): ParsingContext = object : ParsingContext {
        override val builder: PsiBuilder = builder
        override val rule: GrammarRule = GrammarRule.TOP_LEVEL_DECLARATION

        override fun parse(rule: GrammarRule): Boolean {
            assertEquals(this.rule, rule)
            if (parse != null) return parse()
            val parser = KotlinParsing::class.java.getDeclaredMethod(
                "createForTopLevelNonLazy", SemanticWhitespaceAwarePsiBuilder::class.java
            ).apply { isAccessible = true }.invoke(null, SemanticWhitespaceAwarePsiBuilderImpl(builder))
            val start = builder.currentOffset
            KotlinParsing::class.java.getDeclaredMethod("parseTopLevelDeclaration")
                .apply { isAccessible = true }.invoke(parser)
            return builder.currentOffset > start
        }
    }

    @Test
    fun `soft keywords consume identifiers but not escaped or different spellings`() {
        val keyword = SyntaxTokens.softKeyword("modifier")
        val builder = builder("modifier `modifier` modifierName")
        val root = builder.mark()
        assertTrue(builder.consumeKeyword(keyword))
        val offset = builder.currentOffset
        assertFalse(builder.consumeKeyword(keyword))
        assertEquals(offset, builder.currentOffset)
        builder.advanceLexer()
        assertFalse(builder.consumeKeyword(keyword))
        builder.advanceLexer()
        @Suppress("DEPRECATION")
        root.done(KtNodeTypes.KT_FILE)
        assertSame(keyword, builder.treeBuilt.firstChildNode.elementType)
    }

    @Test
    fun `hard keywords require their token type and mismatches do not consume tokens`() {
        val keyword = SyntaxTokens.keyword("custom")
        val builder = builder("custom val")
        val root = builder.mark()
        assertFalse(builder.consumeKeyword(keyword))
        assertEquals(0, builder.currentOffset)
        builder.remapCurrentToken(keyword)
        assertTrue(builder.consumeKeyword(keyword))
        assertTrue(builder.consumeKeyword(KtTokens.VAL_KEYWORD))
        assertTrue(builder.eof())
        root.drop()
    }

    @Test
    fun `prefix becomes part of the Kotlin declaration without nesting declarations`() {
        val source = "modifier val answer = 42"
        val builder = builder(source)
        val root = builder.mark()
        val keyword = SyntaxTokens.softKeyword("modifier")
        assertTrue(context(builder).parseWithPrefix(KtNodeTypes.MODIFIER_LIST) {
            consumeKeyword(keyword)
        })
        assertTrue(builder.eof())
        @Suppress("DEPRECATION")
        root.done(KtNodeTypes.KT_FILE)
        val property = builder.treeBuilt.getChildren(null).single { it.elementType == KtNodeTypes.PROPERTY }
        assertEquals(source, property.text)
        val children = property.getChildren(null)
        val modifiers = children.first { it.elementType == KtNodeTypes.MODIFIER_LIST }
        assertEquals("modifier", modifiers.text.trim())
        assertSame(keyword, modifiers.firstChildNode.elementType)
        assertFalse(children.any { it.elementType == KtNodeTypes.PROPERTY || it.elementType == TokenType.ERROR_ELEMENT })
    }

    @Test
    fun `declined prefix rolls back tokens and diagnostics without invoking Kotlin`() {
        val builder = builder("modifier fun answer() = 42")
        val root = builder.mark()
        assertFalse(context(builder) { fail("Unexpected Kotlin fallback") }.parseWithPrefix(KtNodeTypes.MODIFIER_LIST) {
            advanceLexer()
            error("discarded diagnostic")
            false
        })
        assertEquals(0, builder.currentOffset)
        assertEquals("modifier", builder.tokenText)
        while (!builder.eof()) builder.advanceLexer()
        @Suppress("DEPRECATION")
        root.done(KtNodeTypes.KT_FILE)
        assertFalse(builder.treeBuilt.getChildren(null).any { it.elementType == TokenType.ERROR_ELEMENT })
    }

    @Test
    fun `declined Kotlin suffix and parser exceptions restore the prefix position`() {
        val builder = builder("modifier val answer = 42")
        val root = builder.mark()
        assertFalse(context(builder) { false }.parseWithPrefix(KtNodeTypes.MODIFIER_LIST) {
            advanceLexer()
            true
        })
        assertEquals(0, builder.currentOffset)
        assertFailsWith<IllegalArgumentException> {
            context(builder) { throw IllegalArgumentException("failure") }
                .parseWithPrefix(KtNodeTypes.MODIFIER_LIST) {
                    advanceLexer()
                    true
                }
        }
        assertEquals(0, builder.currentOffset)
        root.drop()
    }

    @Test
    fun `successful callbacks must consume tokens and produce a suffix node`() {
        val builder = builder("modifier val answer = 42")
        val root = builder.mark()
        assertFailsWith<IllegalStateException> {
            context(builder).parseWithPrefix(KtNodeTypes.MODIFIER_LIST) { true }
        }
        assertEquals(0, builder.currentOffset)
        assertFailsWith<IllegalStateException> {
            context(builder) { true }.parseWithPrefix(KtNodeTypes.MODIFIER_LIST) {
                advanceLexer()
                true
            }
        }
        assertEquals(0, builder.currentOffset)
        assertFailsWith<IllegalStateException> {
            context(builder) {
                while (!builder.eof()) builder.advanceLexer()
                true
            }.parseWithPrefix(KtNodeTypes.MODIFIER_LIST) {
                advanceLexer()
                true
            }
        }
        assertEquals(0, builder.currentOffset)
        root.drop()
    }

    @Test
    fun `source replacements preserve identity provenance user data and original text`() {
        val source = "val answer = magic\nval text = \"😀\""
        val file = KtPsiFactory(environment.project).createPhysicalFile("syntax.kt", source)
        val key = Key.create<String>("syntax-test")
        file.putUserData(key, "retained")
        val lowered = file.replaceSyntax(listOf(TextRange(13, 18) to "42", TextRange(4, 10) to "result"))
        assertNotSame(file, lowered)
        assertEquals("val result = 42\nval text = \"😀\"", lowered.text)
        assertEquals(source, file.text)
        assertSame(file.virtualFile, lowered.virtualFile)
        assertSame(file.originalFile, lowered.originalFile)
        assertEquals("retained", lowered.getUserData(key))
        assertSame(file, file.replaceSyntax(emptyList()))
    }

    @Test
    fun `replacement ranges reject overlaps and out of bounds without modifying the file`() {
        val source = "val answer = 42"
        val file = KtPsiFactory(environment.project).createPhysicalFile("syntax.kt", source)
        assertFailsWith<IllegalArgumentException> {
            file.replaceSyntax(listOf(TextRange(0, 5) to "", TextRange(4, 7) to ""))
        }
        assertFailsWith<IllegalArgumentException> {
            file.replaceSyntax(listOf(TextRange(0, source.length + 1) to ""))
        }
        assertEquals(source, file.text)
        assertEquals("val answer = 43!", file.replaceSyntax(listOf(TextRange(13, 15) to "43!")).text)
    }
}