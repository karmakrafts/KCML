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

import dev.karmakrafts.kcml.api.extension.syntax.GrammarRule
import dev.karmakrafts.kcml.api.extension.syntax.ParsingContext
import dev.karmakrafts.kcml.api.extension.syntax.SyntaxTokens
import dev.karmakrafts.kcml.api.extension.syntax.parseWithPrefix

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
import dev.karmakrafts.kcml.api.psi.PsiTextRange
import dev.karmakrafts.kcml.api.psi.consumeKeyword
import dev.karmakrafts.kcml.api.psi.replaceSyntax
import dev.karmakrafts.kcml.psi.k2.K2PsiApi
import dev.karmakrafts.kcml.psi.k2.asKcmlPsiBuilder
import dev.karmakrafts.kcml.psi.k2.element.asK2PsiFile
import dev.karmakrafts.kcml.psi.k2.element.asKcmlPsiElementType
import dev.karmakrafts.kcml.psi.k2.element.asKcmlPsiFile
import org.jetbrains.kotlin.com.intellij.psi.TokenType
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar.ExtensionStorage
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.CompilerConfiguration.Internals
import org.jetbrains.kotlin.lexer.KotlinLexer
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
    private lateinit var psi: K2PsiApi
    private val types get() = psi.builtinElementTypes
    private val tokens get() = SyntaxTokens(psi.factory)

    @BeforeTest
    fun setUp() {
        disposable = Disposer.newDisposable()
        setupIdeaStandaloneExecution()
        environment = KotlinCoreEnvironment.createForProduction(
            disposable,
            CompilerConfiguration().apply { extensionsStorage = ExtensionStorage() },
            EnvironmentConfigFiles.JVM_CONFIG_FILES
        )
        psi = K2PsiApi(environment.project)
    }

    @AfterTest
    fun tearDown() {
        ApplicationManager.getApplication().runWriteAction { Disposer.dispose(disposable) }
    }

    private fun builder(text: String): PsiBuilder = PsiBuilderFactory.getInstance().createBuilder(
        KotlinParserDefinition(), KotlinLexer(), text
    )

    private fun context(nativeBuilder: PsiBuilder, parse: (() -> Boolean)? = null): ParsingContext = object : ParsingContext {
        override val builder = nativeBuilder.asKcmlPsiBuilder()
        override val rule: GrammarRule = GrammarRule.TOP_LEVEL_DECLARATION

        override fun parse(rule: GrammarRule): Boolean {
            assertEquals(this.rule, rule)
            if (parse != null) return parse()
            val parser = KotlinParsing::class.java.getDeclaredMethod(
                "createForTopLevelNonLazy", SemanticWhitespaceAwarePsiBuilder::class.java
            ).apply { isAccessible = true }.invoke(null, SemanticWhitespaceAwarePsiBuilderImpl(nativeBuilder))
            val start = builder.currentOffset
            KotlinParsing::class.java.getDeclaredMethod("parseTopLevelDeclaration")
                .apply { isAccessible = true }.invoke(parser)
            return builder.currentOffset > start
        }
    }

    @Test
    fun `soft keywords consume identifiers but not escaped or different spellings`() {
        val keyword = tokens.softKeyword("modifier")
        val builder = builder("modifier `modifier` modifierName")
        val root = builder.mark()
        assertTrue(types.consumeKeyword(builder.asKcmlPsiBuilder(), keyword))
        val offset = builder.currentOffset
        assertFalse(types.consumeKeyword(builder.asKcmlPsiBuilder(), keyword))
        assertEquals(offset, builder.currentOffset)
        builder.advanceLexer()
        assertFalse(types.consumeKeyword(builder.asKcmlPsiBuilder(), keyword))
        builder.advanceLexer()
        @Suppress("DEPRECATION")
        root.done(KtNodeTypes.KT_FILE)
        assertEquals(keyword, builder.treeBuilt.firstChildNode.elementType.asKcmlPsiElementType())
    }

    @Test
    fun `hard keywords require their token type and mismatches do not consume tokens`() {
        val keyword = tokens.keyword("custom")
        val builder = builder("custom val")
        val root = builder.mark()
        assertFalse(types.consumeKeyword(builder.asKcmlPsiBuilder(), keyword))
        assertEquals(0, builder.currentOffset)
        builder.asKcmlPsiBuilder().remapCurrentToken(keyword)
        assertTrue(types.consumeKeyword(builder.asKcmlPsiBuilder(), keyword))
        assertTrue(types.consumeKeyword(builder.asKcmlPsiBuilder(), types.valKeyword))
        assertTrue(builder.eof())
        root.drop()
    }

    @Test
    fun `prefix becomes part of the Kotlin declaration without nesting declarations`() {
        val source = "modifier val answer = 42"
        val builder = builder(source)
        val root = builder.mark()
        val keyword = tokens.softKeyword("modifier")
        assertTrue(context(builder).parseWithPrefix(types.modifierList) {
            types.consumeKeyword(this, keyword)
        })
        assertTrue(builder.eof())
        @Suppress("DEPRECATION")
        root.done(KtNodeTypes.KT_FILE)
        val property = builder.treeBuilt.getChildren(null).single { it.elementType == KtNodeTypes.PROPERTY }
        assertEquals(source, property.text)
        val children = property.getChildren(null)
        val modifiers = children.first { it.elementType == KtNodeTypes.MODIFIER_LIST }
        assertEquals("modifier", modifiers.text.trim())
        assertEquals(keyword, modifiers.firstChildNode.elementType.asKcmlPsiElementType())
        assertFalse(children.any { it.elementType == KtNodeTypes.PROPERTY || it.elementType == TokenType.ERROR_ELEMENT })
    }

    @Test
    fun `declined prefix rolls back tokens and diagnostics without invoking Kotlin`() {
        val builder = builder("modifier fun answer() = 42")
        val root = builder.mark()
        assertFalse(context(builder) { fail("Unexpected Kotlin fallback") }.parseWithPrefix(types.modifierList) {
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
        assertFalse(context(builder) { false }.parseWithPrefix(types.modifierList) {
            advanceLexer()
            true
        })
        assertEquals(0, builder.currentOffset)
        assertFailsWith<IllegalArgumentException> {
            context(builder) { throw IllegalArgumentException("failure") }
                .parseWithPrefix(types.modifierList) {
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
            context(builder).parseWithPrefix(types.modifierList) { true }
        }
        assertEquals(0, builder.currentOffset)
        assertFailsWith<IllegalStateException> {
            context(builder) { true }.parseWithPrefix(types.modifierList) {
                advanceLexer()
                true
            }
        }
        assertEquals(0, builder.currentOffset)
        assertFailsWith<IllegalStateException> {
            context(builder) {
                while (!builder.eof()) builder.advanceLexer()
                true
            }.parseWithPrefix(types.modifierList) {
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
        val lowered = psi.factory.replaceSyntax(file.asKcmlPsiFile(), listOf(PsiTextRange(13, 18) to "42", PsiTextRange(4, 10) to "result")).asK2PsiFile()
        assertNotSame(file, lowered)
        assertEquals("val result = 42\nval text = \"😀\"", lowered.text)
        assertEquals(source, file.text)
        assertSame(file.virtualFile, lowered.virtualFile)
        assertSame(file.originalFile, lowered.originalFile)
        assertEquals("retained", lowered.getUserData(key))
        assertSame(file, psi.factory.replaceSyntax(file.asKcmlPsiFile(), emptyList()).asK2PsiFile())
    }

    @Test
    fun `replacement ranges reject overlaps and out of bounds without modifying the file`() {
        val source = "val answer = 42"
        val file = KtPsiFactory(environment.project).createPhysicalFile("syntax.kt", source)
        assertFailsWith<IllegalArgumentException> {
            psi.factory.replaceSyntax(file.asKcmlPsiFile(), listOf(PsiTextRange(0, 5) to "", PsiTextRange(4, 7) to ""))
        }
        assertFailsWith<IllegalArgumentException> {
            psi.factory.replaceSyntax(file.asKcmlPsiFile(), listOf(PsiTextRange(0, source.length + 1) to ""))
        }
        assertEquals(source, file.text)
        assertEquals("val answer = 43!", psi.factory.replaceSyntax(file.asKcmlPsiFile(), listOf(PsiTextRange(13, 15) to "43!")).text)
    }
}