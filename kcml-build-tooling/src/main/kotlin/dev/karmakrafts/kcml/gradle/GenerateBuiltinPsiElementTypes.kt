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

package dev.karmakrafts.kcml.gradle

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LIST
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.net.URLClassLoader
import javax.inject.Inject

@CacheableTask
abstract class GenerateBuiltinElementTypes : DefaultTask() {
    enum class Kind {
        API, K2
    }

    init {
        group = "codegen"
    }

    @get:Classpath
    abstract val compilerClasspath: ConfigurableFileCollection

    @get:Input
    abstract val kind: Property<Kind>

    @get:OutputDirectory
    abstract val sources: DirectoryProperty

    @get:Inject
    protected abstract val fileSystemOperations: FileSystemOperations

    private data class Catalog(val owner: ClassName, val elementKind: String)

    private data class Element(
        val name: String,
        val catalog: Catalog,
        val fieldName: String,
        val isKeyword: Boolean,
        val needsKeywordCast: Boolean,
        val spelling: String?
    ) {
        val type: ClassName get() = if (isKeyword) psiKeywordType else psiElementType
    }

    @TaskAction
    fun generate() {
        val outputKind = kind.get()
        val elements = readElements(outputKind)
        val file = when (outputKind) {
            Kind.API -> generateApi(elements)
            Kind.K2 -> generateK2(elements)
        }
        val outputDirectory = sources.get().asFile
        fileSystemOperations.delete { delete(outputDirectory) }
        file.writeGeneratedKotlin(outputDirectory)
    }

    private fun readElements(outputKind: Kind): List<Element> {
        // Use the catalog's compiler, not the compiler on the Gradle Kotlin DSL classpath.
        val urls = compilerClasspath.files.map { it.toURI().toURL() }.toTypedArray()
        return URLClassLoader(urls, ClassLoader.getPlatformClassLoader()).use { loader ->
            val types = CompilerTypes(loader)
            val names = mutableSetOf<String>()
            catalogs.flatMap { catalog ->
                types.fields(catalog).map { field ->
                    val element = readElement(catalog, field, types, outputKind)
                    check(names.add(element.name)) {
                        "Duplicate PSI catalog property '${element.name}' for ${catalog.owner.simpleName}.${field.name}"
                    }
                    element
                }
            }
        }
    }

    private class CompilerTypes(private val loader: ClassLoader) {
        private val elementType = loader.loadClass("org.jetbrains.kotlin.com.intellij.psi.tree.IElementType")
        val keywordType: Class<*> = loader.loadClass(ktKeywordToken.canonicalName)
        private val singleValueType = loader.loadClass("org.jetbrains.kotlin.lexer.KtSingleValueToken")
        private val getValue = singleValueType.getMethod("getValue")

        fun fields(catalog: Catalog): List<Field> =
            loader.loadClass(catalog.owner.canonicalName).declaredFields.filter {
                Modifier.isPublic(it.modifiers) && Modifier.isStatic(it.modifiers) && elementType.isAssignableFrom(
                    it.type
                ) &&
                    // KtTokens.WHITE_SPACE already exposes this shared token.
                    !(catalog.owner == tokenType && it.name == "WHITE_SPACE")
            }.sortedBy { it.name }

        fun spelling(value: Any?): String? =
            if (singleValueType.isInstance(value)) getValue.invoke(value) as String else null
    }

    private fun readElement(catalog: Catalog, field: Field, types: CompilerTypes, outputKind: Kind): Element {
        val value = if (catalog.owner == ktTokens) field.get(null) else null
        val declaredKeyword = types.keywordType.isAssignableFrom(field.type)
        val isKeyword = declaredKeyword || types.keywordType.isInstance(value)
        return Element(
            propertyName(catalog, field.name),
            catalog,
            field.name,
            isKeyword,
            isKeyword && !declaredKeyword,
            if (outputKind == Kind.API) types.spelling(value) else null
        )
    }

    private fun propertyName(catalog: Catalog, fieldName: String): String = when (catalog.owner) {
        ktNodeTypes -> nodeNames[fieldName] ?: camelCase(fieldName)
        kdocTokens -> camelCase(if (fieldName.startsWith("KDOC")) fieldName else "KDOC_$fieldName")
        else -> camelCase(fieldName)
    }

    private fun camelCase(name: String): String = name.lowercase().split('_').let { parts ->
        parts.first() + parts.drop(1).joinToString("") { it.replaceFirstChar(Char::uppercaseChar) }
    }

    private fun generateApi(elements: List<Element>): FileSpec {
        val type = TypeSpec.interfaceBuilder(builtinElementTypes).addKdoc(
            "Built-in Kotlin PSI node and token types, including KDoc and shared PSI types.\n" + "Compare types with `==`, not by debug name.\n"
        ).addProperties(elements.map(::apiProperty)).addProperty(
            PropertySpec.builder("modifierKeywords", modifierKeywordList)
                .addKdoc("The keyword tokens recognized by Kotlin as declaration modifiers.\n")
                .build()
        ).build()
        return sourceFile(builtinElementTypes, type)
    }

    private fun apiProperty(element: Element): PropertySpec = PropertySpec.builder(element.name, element.type)
        .addKdoc("%L\n", docs[element.name] ?: defaultDoc(element))
        .build()

    private fun defaultDoc(element: Element): String {
        val spelling = element.spelling
        if (!spelling.isNullOrEmpty() && "*/" !in spelling && '`' !in spelling) {
            return "The `$spelling` ${if (element.isKeyword) "keyword " else ""}token."
        }
        val label = element.name.replace(wordBoundary, "$1 $2").lowercase().replace("kdoc", "KDoc")
        return "The $label ${element.catalog.elementKind}."
    }

    private fun generateK2(elements: List<Element>): FileSpec {
        // The catalog includes compiler aliases.
        val type = TypeSpec.objectBuilder(k2BuiltinElementTypes)
            .addModifiers(KModifier.INTERNAL)
            .addSuperinterface(builtinElementTypes)
            .addAnnotation(AnnotationSpec.builder(Suppress::class).addMember("%S", "DEPRECATION").build())
            .addProperties(elements.map(::k2Property))
            .addProperty(
                PropertySpec.builder("modifierKeywords", modifierKeywordList, KModifier.OVERRIDE)
                    .delegate("%M(::%N)", lazy, "createModifierKeywords")
                    .build()
            )
            .addFunction(createModifierKeywords())
            .build()
        return sourceFile(k2BuiltinElementTypes, type)
    }

    private fun k2Property(element: Element): PropertySpec {
        val field = CodeBlock.of("%T.%N", element.catalog.owner, element.fieldName)
        val receiver = if (element.needsKeywordCast) CodeBlock.of("(%L as %T)", field, ktKeywordToken) else field
        return PropertySpec.builder(element.name, element.type, KModifier.OVERRIDE)
            .delegate("%M(%L::%M)", lazy, receiver, asKcmlPsiElementType)
            .build()
    }

    private fun createModifierKeywords(): FunSpec = FunSpec.builder("createModifierKeywords")
        .addModifiers(KModifier.PRIVATE)
        .returns(modifierKeywordList)
        .addStatement(
            "return %T.unmodifiableList(%T.MODIFIER_KEYWORDS_ARRAY.map(%T::%M))",
            ClassName("java.util", "Collections"),
            ktTokens,
            ktKeywordToken,
            asKcmlPsiElementType
        )
        .build()

    private fun sourceFile(name: ClassName, type: TypeSpec): FileSpec =
        FileSpec.builder(name.packageName, name.simpleName)
            .indent("    ")
            .addFileComment(licenseHeader)
            .addFileComment("\nGenerated by %L.\n", path)
            .addType(type)
            .build()

    private companion object {
        private val licenseHeader = """
            Copyright 2026 Karma Krafts

            Licensed under the Apache License, Version 2.0 (the "License");
            you may not use this file except in compliance with the License.
            You may obtain a copy of the License at

            http://www.apache.org/licenses/LICENSE-2.0

            Unless required by applicable law or agreed to in writing, software
            distributed under the License is distributed on an "AS IS" BASIS,
            WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
            See the License for the specific language governing permissions and
            limitations under the License.
        """.trimIndent() + "\n"

        private val builtinElementTypes = ClassName("dev.karmakrafts.kcml.api.psi", "BuiltinElementTypes")
        private val k2BuiltinElementTypes = ClassName("dev.karmakrafts.kcml.psi.k2", "K2BuiltinElementTypes")
        private val psiElementType = ClassName("dev.karmakrafts.kcml.api.psi.element", "PsiElementType")
        private val psiKeywordType = ClassName("dev.karmakrafts.kcml.api.psi.element", "PsiKeywordType")
        private val modifierKeywordList = LIST.parameterizedBy(psiKeywordType)
        private val lazy = MemberName("kotlin", "lazy")
        private val asKcmlPsiElementType = MemberName("dev.karmakrafts.kcml.psi.k2.element", "asKcmlPsiElementType")
        private val ktKeywordToken = ClassName("org.jetbrains.kotlin.lexer", "KtKeywordToken")
        private val ktNodeTypes = ClassName("org.jetbrains.kotlin", "KtNodeTypes")
        private val ktTokens = ClassName("org.jetbrains.kotlin.lexer", "KtTokens")
        private val kdocTokens = ClassName("org.jetbrains.kotlin.kdoc.lexer", "KDocTokens")
        private val tokenType = ClassName("org.jetbrains.kotlin.com.intellij.psi", "TokenType")
        private val catalogs = listOf(
            Catalog(ktNodeTypes, "node"),
            Catalog(ktTokens, "token"),
            Catalog(kdocTokens, "token"),
            Catalog(ClassName("org.jetbrains.kotlin.kdoc.parser", "KDocElementTypes"), "node"),
            Catalog(tokenType, "type")
        )
        private val wordBoundary = Regex("([a-z])([A-Z])")
        private val nodeNames = mapOf(
            "CLASS" to "classDeclaration",
            "FUN" to "function",
            "TYPEALIAS" to "typeAlias",
            "NULL" to "nullConstant",
            "PARENTHESIZED" to "parenthesizedExpression",
            "RETURN" to "returnExpression",
            "THROW" to "throwExpression",
            "CONTINUE" to "continueExpression",
            "BREAK" to "breakExpression",
            "IF" to "ifExpression",
            "ELSE" to "elseBranch",
            "TRY" to "tryExpression",
            "FOR" to "forExpression",
            "WHILE" to "whileExpression",
            "DO_WHILE" to "doWhileExpression",
            "WHEN" to "whenExpression"
        )
        private val docs = mapOf(
            "file" to "The root node of a Kotlin source file.",
            "ktFile" to "The compiler alias for [file].",
            "function" to "A function declaration node.",
            "property" to "A property or local variable declaration node.",
            "contextReceiverList" to "The compiler alias for [contextParameterList].",
            "modifierList" to "A declaration's modifier list node.",
            "integerConstant" to "An integer literal expression node, not its lexer token.",
            "eof" to "The parser's end-of-file sentinel; [PsiLexer.tokenType] returns `null` at end of input.",
            "eolComment" to "A `//` line comment token.",
            "docComment" to "A KDoc comment token, also exposed as [kdoc].",
            "whiteSpace" to "A whitespace token shared with the underlying PSI host.",
            "floatLiteral" to "A floating-point literal token, not its [floatConstant] PSI node.",
            "identifier" to "An identifier token, including backtick-escaped identifiers.",
            "eolOrSemicolon" to "A parser sentinel matching a newline, semicolon, or end of input.",
            "defaultVisibilityKeyword" to "The compiler alias for [publicKeyword].",
            "kdoc" to "The KDoc comment node, also exposed as [docComment].",
            "kdocLpar" to "A left parenthesis in KDoc.",
            "kdocRpar" to "A right parenthesis in KDoc."
        )
    }
}
