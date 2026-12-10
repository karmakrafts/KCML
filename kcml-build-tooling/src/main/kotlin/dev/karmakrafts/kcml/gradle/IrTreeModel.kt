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

import com.squareup.kotlinpoet.ANY
import com.squareup.kotlinpoet.BOOLEAN
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.INT
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LIST
import com.squareup.kotlinpoet.MAP
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.STAR
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeName

internal const val irApiPackage = "dev.karmakrafts.kcml.api.ir"
internal const val irElementPackage = "$irApiPackage.element"
internal const val k2IrElementPackage = "dev.karmakrafts.kcml.ir.k2.element"

internal class IrNode(
    val name: String,
    compilerName: String?,
    val doc: String,
    vararg val parents: String,
    val properties: List<IrProperty> = emptyList(),
    val functions: List<FunSpec> = emptyList(),
    compilerHasTypeParameter: Boolean = false
) {
    val apiType = api(name)
    val compilerType = compilerName?.let { ClassName.bestGuess("org.jetbrains.kotlin.ir.$it") }
    val compilerUsage = if (compilerHasTypeParameter) checkNotNull(compilerType).parameterizedBy(STAR) else compilerType
    val wrapper = ClassName(k2IrElementPackage, "K2$name")
    val visitName = "visit${name.removePrefix("Ir")}"
}

internal class IrProperty(
    val name: String,
    val type: TypeName,
    val getter: CodeBlock? = null,
    val setter: CodeBlock? = null,
    val doc: String
)

private fun api(name: String) = ClassName(irElementPackage, name)
private fun declarations(name: String) = ClassName("org.jetbrains.kotlin.ir.declarations", name)
private fun expressions(name: String) = ClassName("org.jetbrains.kotlin.ir.expressions", name)
private fun member(name: String) = MemberName(k2IrElementPackage, name)
private fun code(format: String, vararg args: Any) = CodeBlock.of(format, *args)
private fun list(type: TypeName) = LIST.parameterizedBy(type)
private fun read(name: String, type: TypeName, getter: String, doc: String) = IrProperty(name, type, code(getter), doc = doc)
private fun type(name: String, doc: String) = IrProperty(
    name, api("IrType"), code("delegate.%N.asKcmlIrType(builtIns)", name), code("delegate.%N = value.asK2IrType()", name), doc
)

private val irType = api("IrType")
private val typeParameter = api("IrTypeParameter")
private val typeArgument = api("IrTypeArgument")
private val expression = api("IrExpression")
private val expressionOrNull = expression.copy(nullable = true)
private val patchParents = MemberName("org.jetbrains.kotlin.ir.util", "patchDeclarationParents")

// Parents precede their specializations; the first parent supplies the default transformer hook.
internal val irNodes = listOf(
    IrNode("IrElement", "IrElement", "An IR tree node. Offsets are null when there is no corresponding source location.", properties = listOf(
        IrProperty("startOffset", INT.copy(nullable = true), doc = "The start offset of this node in the source, or null if unavailable."),
        IrProperty("endOffset", INT.copy(nullable = true), doc = "The end offset of this node in the source, or null if unavailable."),
        IrProperty("children", list(api("IrElement")), doc = "Immediate child nodes in traversal order, excluding the node itself.")
    )),
    IrNode("IrStatement", "IrStatement", "A node that can occur in a statement list.", "IrElement"),
    IrNode("IrDeclarationContainer", "declarations.IrDeclarationContainer", "A node that directly contains declarations.", "IrElement", properties = listOf(
        read("declarations", list(api("IrDeclaration")), "delegate.asKcmlIrDeclarations(builtIns)",
            "Declarations directly contained by this node, excluding declarations nested within its members.")
    )),
    IrNode("IrBody", "expressions.IrBody", "An executable body, whose immediate content is available through [IrElement.children].", "IrElement"),
    IrNode("IrBlockBody", "expressions.IrBlockBody", "An executable body containing a list of statements.", "IrBody", properties = listOf(
        IrProperty("statements", list(api("IrStatement")), code("delegate.statements.map { it.asKcmlIrElement(builtIns) as %T }", api("IrStatement")),
            code("""
                val statements = value.map { it.requireK2IrElement<%T>() }
                delegate.statements.clear()
                delegate.statements.addAll(statements)
            """.trimIndent(), ClassName("org.jetbrains.kotlin.ir", "IrStatement")),
            "Statements in execution order. The caller must ensure declarations have the correct parents.")
    )),
    IrNode("IrExpressionBody", "expressions.IrExpressionBody", "An executable body containing a single expression.", "IrBody", properties = listOf(
        IrProperty("expression", expression, code("delegate.expression.asKcmlIrExpression(builtIns)"),
            code("delegate.expression = value.requireK2IrElement<%T>()", expressions("IrExpression")),
            "The single expression that makes up this body.")
    )),
    IrNode("IrDeclaration", "declarations.IrDeclaration", "A declaration with stable symbol identity. [origin] is a host-defined label.", "IrStatement", properties = listOf(
        IrProperty("name", STRING.copy(nullable = true), code("(delegate as? %T)?.name?.asString()", declarations("IrDeclarationWithName")),
            doc = "The compiler-reported name, or null for declarations that do not have a name."),
        read("symbol", api("IrSymbol"), "delegate.symbol.asKcmlIrSymbol(builtIns)", "The symbol that identifies this declaration."),
        read("parent", api("IrElement").copy(nullable = true), "delegate.readParentOrNull()?.asKcmlIrElement(builtIns)",
            "The enclosing IR node that owns this declaration, or null if its parent has not been set."),
        read("origin", STRING, "delegate.origin.toString()", "A host-defined label describing the declaration's origin.")
    )),
    IrNode("IrTypeParametersContainer", "declarations.IrTypeParametersContainer", "A declaration that owns generic type parameters.", "IrDeclaration", properties = listOf(
        IrProperty("typeParameters", list(typeParameter), code("delegate.typeParameters.map { K2IrTypeParameter(it, builtIns) }"),
            doc = "Type parameters declared directly on this declaration, in declaration order. Does not include parameters from enclosing declarations.")
    )),
    IrNode("IrTypeParameter", "declarations.IrTypeParameter", "A generic type parameter declaration.", "IrDeclaration", properties = listOf(
        IrProperty("index", INT, code("delegate.index"), doc = "The parameter's index reported by the host compiler."),
        IrProperty("variance", api("IrVariance"), code("delegate.variance.asKcmlIrVariance()"), doc = "The declaration-site variance."),
        IrProperty("isReified", BOOLEAN, code("delegate.isReified"), doc = "Whether the parameter is reified."),
        IrProperty("upperBounds", list(irType), code("delegate.superTypes.map { it.asKcmlIrType(builtIns) }"),
            code("delegate.superTypes = value.map { it.asK2IrType() }"), "The upper bounds, which may reference other in-scope type parameters."),
        IrProperty("defaultType", irType, code("delegate.%M.asKcmlIrType(builtIns)", MemberName("org.jetbrains.kotlin.ir.types", "defaultType")),
            doc = "A type referring to this parameter, rather than to any of its bounds.")
    )),
    IrNode("IrTypeAlias", "declarations.IrTypeAlias", "A type alias and its expanded type.", "IrTypeParametersContainer", properties = listOf(
        type("expandedType", "The underlying expanded type, which may refer to the alias's type parameters.")
    )),
    IrNode("IrExpression", "expressions.IrExpression", "A typed expression.", "IrStatement", properties = listOf(
        type("type", "The static type of the value produced by this expression.")
    )),
    IrNode("IrMemberAccess", "expressions.IrMemberAccessExpression", "An access to a callable, including calls and callable references represented as member accesses.", "IrExpression", properties = listOf(
        read("target", api("IrSymbol"), "delegate.symbol.asKcmlIrSymbol(builtIns)", "The symbol of the callable this access refers to."),
        IrProperty("typeArguments", list(irType.copy(nullable = true)), code("delegate.typeArguments.map { it?.asKcmlIrType(builtIns) }"), code("""
            require(value.size == delegate.typeArguments.size) { %S }
            val arguments = value.map { it?.asK2IrType() }
            arguments.forEachIndexed { index, argument -> delegate.typeArguments[index] = argument }
        """.trimIndent(), "The replacement must have the same number of type argument slots"),
            "Type argument slots in compiler order, including inferred types. Null denotes an unset slot, not a star projection.\n" +
                "For constructors, class arguments precede constructor arguments. Replacements preserve slot count and do not update the expression's type.")
    ), compilerHasTypeParameter = true),
    IrNode("IrCall", "expressions.IrFunctionAccessExpression", "A function or constructor invocation. Missing argument slots are represented by null.", "IrMemberAccess", properties = listOf(
        IrProperty("arguments", list(expressionOrNull), code("delegate.arguments.map { it?.asKcmlIrExpression(builtIns) }"), code("""
            require(value.size == delegate.arguments.size) { %S }
            val arguments = value.map { it?.requireK2IrElement<%T>() }
            arguments.forEachIndexed { index, argument -> delegate.arguments[index] = argument }
        """.trimIndent(), "The replacement must have the same number of argument slots", expressions("IrExpression")),
            "Argument slots in parameter order, including receivers and context arguments. Null denotes an unset slot. " +
                "A replacement list must preserve the number of slots.")
    )),
    IrNode("IrConstant", "expressions.IrConst", "A Kotlin literal value, including null.", "IrExpression", properties = listOf(
        read("value", ANY.copy(nullable = true), "delegate.value", "The literal value represented by this node, including null for a null literal.")
    )),
    IrNode("IrClass", "declarations.IrClass", "A class-like declaration and its members.", "IrTypeParametersContainer", "IrDeclarationContainer", properties = listOf(
        IrProperty("defaultType", irType, code("delegate.%M.asKcmlIrType(builtIns)", MemberName("org.jetbrains.kotlin.ir.util", "defaultType")),
            doc = "The class type with its type parameters as arguments, including captured parameters where applicable."),
        IrProperty("superTypes", list(irType), code("delegate.superTypes.map { it.asKcmlIrType(builtIns) }"),
            code("delegate.superTypes = value.map { it.asK2IrType() }"),
            "Direct superclass and superinterface types, including their type arguments where applicable.")
    )),
    IrNode("IrField", "declarations.IrField", "A field and its optional initializer expression.", "IrDeclaration", properties = listOf(
        type("type", "The declared type of the value stored in this field."),
        IrProperty("initializer", expressionOrNull, code("delegate.initializer?.expression?.asKcmlIrExpression(builtIns)"),
            code("delegate.initializer = value?.asK2IrExpressionBody(delegate)"),
            "The field's initializer expression, or null if none is present. Assigning null removes the initializer.")
    )),
    IrNode("IrFunction", "declarations.IrFunction", "A function or constructor. [parameters] includes receivers and context parameters.", "IrTypeParametersContainer", properties = listOf(
        type("returnType", "The callable's declared return type."),
        read("parameters", list(api("IrValueParameter")), "delegate.parameters.map { K2IrValueParameter(it, builtIns) }",
            "Value parameters in compiler order, including dispatch and extension receivers and context parameters when present."),
        IrProperty("body", api("IrBody").copy(nullable = true), code("delegate.body?.asKcmlIrBody(builtIns)"),
            code("delegate.body = value?.requireK2IrElement<%T>()?.%M(delegate)", expressions("IrBody"), patchParents),
            "The callable's executable body, or null if absent, as in an abstract function. Assigning null removes the body.")
    )),
    IrNode("IrProperty", "declarations.IrProperty", "A property with optional accessor and backing field declarations. Generic property parameters are available on its accessors.", "IrDeclaration", properties = listOf(
        read("getter", api("IrFunction").copy(nullable = true), "delegate.getter?.let { K2IrFunction(it, builtIns) }",
            "The getter declaration, or null if no getter is present in the IR."),
        read("setter", api("IrFunction").copy(nullable = true), "delegate.setter?.let { K2IrFunction(it, builtIns) }",
            "The setter declaration, or null if no setter is present in the IR, as for a read-only property."),
        read("backingField", api("IrField").copy(nullable = true), "delegate.backingField?.let { K2IrField(it, builtIns) }",
            "The backing field declaration, or null if this property has no backing field.")
    )),
    IrNode("IrValueDeclaration", "declarations.IrValueDeclaration", "A parameter or local value that can be read in its scope.", "IrDeclaration", properties = listOf(
        type("type", "The declared type of this parameter or local value.")
    )),
    IrNode("IrValueParameter", "declarations.IrValueParameter", "A function parameter and its optional default expression.", "IrValueDeclaration", properties = listOf(
        IrProperty("kind", ClassName(irApiPackage, "IrParameterKind"), code("delegate.%M()", member("asKcmlIrParameterKind")),
            doc = "The parameter's role: dispatch receiver, extension receiver, context parameter, or regular value parameter."),
        IrProperty("defaultValue", expressionOrNull, code("delegate.defaultValue?.expression?.asKcmlIrExpression(builtIns)"),
            code("delegate.defaultValue = value?.asK2IrExpressionBody(delegate)"),
            "The default argument expression stored on this parameter, or null if none is present. Assigning null removes it.")
    )),
    IrNode("IrFile", "declarations.IrFile", "An IR file with its compiler-reported path and Kotlin package.", "IrDeclarationContainer", properties = listOf(
        read("path", STRING, "delegate.fileEntry.name", "The source path reported by the compiler; it need not be absolute."),
        read("packageName", STRING, "delegate.packageFqName.asString()", "The fully qualified Kotlin package name, or an empty string for the root package.")
    )),
    IrNode("IrModule", "declarations.IrModuleFragment", "The current compilation's IR module.", "IrElement", properties = listOf(
        read("name", STRING, "delegate.name.asString()", "The module name reported by the compiler."),
        read("files", list(api("IrFile")), "delegate.files.map { K2IrFile(it, builtIns) }", "The IR files contained in this module.")
    )),
    IrNode("IrSymbol", null, "A reference by declaration identity; [owner] can be absent for an unbound symbol.", properties = listOf(
        IrProperty("owner", api("IrDeclaration").copy(nullable = true),
            doc = "The declaration this symbol is bound to, or null if the symbol is unbound or has no declaration owner.")
    )),
    IrNode("IrType", null, "A Kotlin IR type. [isNullable] means this type accepts null.", properties = listOf(
        IrProperty("isNullable", BOOLEAN, doc = "Whether this type accepts null."),
        IrProperty("isArray", BOOLEAN, doc = "Whether this is a Kotlin array type, including nullable and specialized arrays."),
        IrProperty("isStarProjected", BOOLEAN, doc = "Whether any direct type argument is a star projection (`*`). Nested arguments are not inspected."),
        IrProperty("classifier", api("IrSymbol").copy(nullable = true), doc = "The symbol of the class or type parameter referred to by this type, if available."),
        IrProperty("typeParameter", typeParameter.copy(nullable = true), doc = "The referenced generic parameter for a type such as `T` or `T?`, or null for a class type such as `List<T>` or `String`."),
        IrProperty("typeArguments", list(typeArgument), doc = "Direct type arguments in compiler order, including variance and star projections."),
        IrProperty("typeParameters", list(typeParameter), doc = "The class parameters for the type's argument slots, including captured outer parameters. Empty when there is no bound class classifier.")
    ), functions = listOf(
        FunSpec.builder("nullable").addModifiers(KModifier.PUBLIC, KModifier.ABSTRACT).returns(irType)
            .addKdoc("Returns the nullable form of this type without modifying it. Calling this again does not add another layer of nullability.")
            .build(),
        FunSpec.builder("array").addModifiers(KModifier.PUBLIC, KModifier.ABSTRACT).returns(irType)
            .addKdoc("Returns a non-null Kotlin [Array] with this type as its element type.\n" +
                "Element nullability is preserved, and primitive element types use the generic [Array] rather than a specialized primitive array.")
            .build(),
        FunSpec.builder("elementType").addModifiers(KModifier.PUBLIC, KModifier.ABSTRACT).returns(irType.copy(nullable = true))
            .addKdoc("Returns the immediate element type of this array, or null if this is not an array.\n" +
                "For a star-projected array, returns the nullable form of [Any].")
            .build(),
        FunSpec.builder("arrayType").addModifiers(KModifier.PUBLIC, KModifier.ABSTRACT).returns(irType)
            .addKdoc("Returns this type unchanged if it is already an array, preserving its nullability.\n" +
                "Otherwise, returns the same type as [array]. Use [array] to add another dimension to an existing array.")
            .build(),
        FunSpec.builder("starProjected").addModifiers(KModifier.PUBLIC, KModifier.ABSTRACT).returns(irType)
            .addKdoc("Returns this type with every direct type argument replaced by a star projection (`*`), preserving nullability.\n" +
                "Returns this type unchanged if it has no type arguments or all of them are already stars.")
            .build(),
        FunSpec.builder("withTypeArguments").addModifiers(KModifier.PUBLIC, KModifier.ABSTRACT).returns(irType)
            .addParameter("arguments", list(typeArgument))
            .addKdoc("Returns a new instantiation with the given direct [arguments], preserving the classifier and nullability.\n" +
                "For example, use [IrClass.defaultType] for a generic class and pass concrete projections. " +
                "The number of slots must not change. Callers must respect variance and upper bounds.")
            .build(),
        FunSpec.builder("substitute").addModifiers(KModifier.PUBLIC, KModifier.ABSTRACT).returns(irType)
            .addParameter("arguments", MAP.parameterizedBy(typeParameter, irType))
            .addKdoc("Replaces references to the specified parameters with their corresponding types, including in nested arguments.\n" +
                "Parameters not in [arguments] are left alone. Substitution uses declaration identity rather than names.")
            .build()
    ))
)