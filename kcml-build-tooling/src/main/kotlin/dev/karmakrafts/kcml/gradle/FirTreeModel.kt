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

import com.squareup.kotlinpoet.BOOLEAN
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.INT
import com.squareup.kotlinpoet.LIST
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeName

internal const val firApiPackage = "dev.karmakrafts.kcml.api.fir"
internal const val firElementPackage = "$firApiPackage.element"
internal const val k2FirPackage = "dev.karmakrafts.kcml.fir.k2"
internal const val k2FirElementPackage = "$k2FirPackage.element"

internal class FirInterface(
    val type: ClassName,
    val doc: String,
    val parents: List<ClassName> = emptyList(),
    val properties: List<FirProperty> = emptyList(),
    val functions: List<FirFunction> = emptyList()
)

internal class FirFunction(
    val name: String,
    val type: TypeName,
    val doc: String,
    val implementation: CodeBlock,
    val parameters: List<ParameterSpec> = emptyList(),
    val hasDefault: Boolean = false
)

internal class FirProperty(
    val name: String,
    val type: TypeName,
    val doc: String,
    val getter: CodeBlock? = null,
    val getterOptIn: ClassName? = null,
    val defaultGetter: CodeBlock? = null
)

internal class FirNode(
    name: String,
    val compilerType: ClassName,
    doc: String,
    val parent: FirNode? = null,
    val parameter: String = "declaration",
    wrapperName: String = "K2$name",
    val fileName: String = wrapperName,
    val dispatch: MemberName? = null,
    val compareByIdentity: Boolean = true,
    extraParents: List<ClassName> = emptyList(),
    properties: List<FirProperty> = emptyList(),
    functions: List<FirFunction> = emptyList()
) {
    val api: FirInterface = FirInterface(element(name), doc, listOfNotNull(parent?.api?.type) + extraParents, properties, functions)
    val wrapper = ClassName(k2FirElementPackage, wrapperName)
}

private fun element(name: String) = ClassName(firElementPackage, name)
private fun declaration(name: String) = ClassName("org.jetbrains.kotlin.fir.declarations", name)
private fun typeRef(name: String) = ClassName("org.jetbrains.kotlin.fir.types", name)
private fun list(type: TypeName) = LIST.parameterizedBy(type)
private fun code(format: String, vararg args: Any) = CodeBlock.of(format, *args)
private fun member(name: String) = MemberName(k2FirElementPackage, name)

private val firRoot = FirNode(
    "FirElement", ClassName("org.jetbrains.kotlin.fir", "FirElement"),
    "A read-only view of a FIR node at its current resolve phase.",
    parameter = "delegate", wrapperName = "K2Element", dispatch = member("wrapK2FirElement"),
    properties = listOf(
        FirProperty("sourceStartOffset", INT.copy(nullable = true), "Inclusive source offset, or `null` if the node has no source.",
            code("delegate.source?.startOffset")),
        FirProperty("sourceEndOffset", INT.copy(nullable = true), "Exclusive source offset, or `null` if the node has no source.",
            code("delegate.source?.endOffset")),
        FirProperty("children", list(element("FirElement")), "Direct children in host visitor order. Reading them does not advance resolution.",
            code("delegate.%M()", member("kcmlFirChildren")))
    )
)

private val firDeclaration = FirNode(
    "FirDeclaration", declaration("FirDeclaration"), "A declaration node in the FIR tree.", firRoot,
    // Keep the existing JVM file facade for asKcmlFirDeclaration.
    wrapperName = "K2Declaration", fileName = "K2FirDeclaration", dispatch = member("asKcmlFirDeclaration"),
    properties = listOf(
        FirProperty("symbol", ClassName(firApiPackage, "FirSymbol"), "Compiler symbol identifying this declaration.",
            code("delegate.symbol.%M()", member("asKcmlFirSymbol")))
    )
)

private fun valueParameters(doc: String) = FirProperty(
    "valueParameters", list(firDeclaration.api.type), doc,
    code("delegate.valueParameters.map { it.%M() }", checkNotNull(firDeclaration.dispatch))
)

private fun returnTypeRef(doc: String) = FirProperty(
    "returnTypeRef", element("FirTypeRef"), doc,
    code("%T(delegate.returnTypeRef)", ClassName(k2FirElementPackage, "K2FirTypeRef"))
)

private fun typeParameters() = FirProperty(
    "typeParameters", list(element("FirTypeParameter")), "Type parameters declared directly on this declaration, in order.",
    code("delegate.typeParameters.filterIsInstance<%T>().map { %T(it) }",
        declaration("FirTypeParameter"), ClassName(k2FirElementPackage, "K2FirTypeParameter")),
    defaultGetter = code("emptyList()")
)

// Siblings are tried in model order by the dispatcher for their parent.
internal val firNodes = listOf(
    firRoot,
    firDeclaration,
    FirNode("FirClass", declaration("FirClass"), "A class, interface, or object declaration.", firDeclaration,
        properties = listOf(
            FirProperty("name", STRING, "Simple name of the declaration.",
                code("(delegate as? %T)?.name?.asString() ?: %T.ANONYMOUS_STRING",
                    declaration("FirRegularClass"), ClassName("org.jetbrains.kotlin.name", "SpecialNames"))),
            FirProperty("declarations", list(firDeclaration.api.type), "Declarations currently attached to this node, excluding inherited members.",
                code("delegate.declarations.map { it.%M() }", checkNotNull(firDeclaration.dispatch)),
                getterOptIn = declaration("DirectDeclarationsAccess")),
            typeParameters()
        )),
    FirNode("FirFunction", declaration("FirNamedFunction"), "A named function declaration.", firDeclaration,
        properties = listOf(
            FirProperty("name", STRING, "Simple name of the function.", code("delegate.name.asString()")),
            returnTypeRef("Reference to the return type at the current resolve phase."),
            valueParameters("Value parameter declarations in parameter order, excluding receivers."),
            typeParameters()
        )),
    FirNode("FirConstructor", declaration("FirConstructor"), "A primary or secondary constructor declaration.", firDeclaration,
        properties = listOf(
            FirProperty("isPrimary", BOOLEAN, "Whether this is the owning class's primary constructor.", code("delegate.isPrimary")),
            valueParameters("Value parameter declarations in parameter order.")
        )),
    FirNode("FirProperty", declaration("FirProperty"), "A property declaration, either read-only or mutable.", firDeclaration,
        properties = listOf(
            FirProperty("name", STRING, "Simple name of the property.", code("delegate.name.asString()")),
            returnTypeRef("Reference to the property type at the current resolve phase."),
            FirProperty("isVal", BOOLEAN, "`true` for a read-only `val`; `false` for a mutable `var`.", code("delegate.isVal")),
            typeParameters()
        )),
    FirNode("FirTypeParameter", declaration("FirTypeParameter"), "A declared generic type parameter.", firDeclaration,
        properties = listOf(
            FirProperty("name", STRING, "Simple name of the type parameter.", code("delegate.name.asString()")),
            FirProperty("bounds", list(element("FirTypeRef")), "Upper bound references at the current resolve phase.",
                code("delegate.bounds.map { %T(it) }", ClassName(k2FirElementPackage, "K2FirTypeRef")))
        )),
    FirNode("FirExpression", ClassName("org.jetbrains.kotlin.fir.expressions", "FirExpression"), "An expression node in the FIR tree.",
        firRoot, parameter = "expression"),
    FirNode("FirTypeRef", typeRef("FirTypeRef"), "A reference to a type in the FIR tree, distinct from the semantic type itself.",
        firRoot, parameter = "typeRef", properties = listOf(
            FirProperty("resolvedType", element("FirType").copy(nullable = true),
                "The type already recorded by the host, or `null` if the reference is not resolved.",
                code("(delegate as? %T)?.coneType?.%M()", typeRef("FirResolvedTypeRef"), member("asKcmlFirType")))
        ))
)

private val firTypeName = element("FirType")
private val firProjections = list(element("FirTypeProjection"))

private val standardClassIds = ClassName("org.jetbrains.kotlin.name", "StandardClassIds")
private val constructClassLikeType = MemberName("org.jetbrains.kotlin.fir.types", "constructClassLikeType")
private val coneProjection = typeRef("ConeTypeProjection")
private val coneStar = typeRef("ConeStarProjection")

private fun builtinType(
    name: String,
    classId: CodeBlock = code("%T.%N", standardClassIds, name),
    arity: Int = 0,
    nullable: Boolean = false
): FirProperty {
    val arguments = CodeBlock.builder().apply {
        if (arity > 0) add("Array<%T>(%L) { %T }", coneProjection, arity, coneStar)
        if (nullable) add(if (arity > 0) ", isMarkedNullable = true" else "isMarkedNullable = true")
    }.build()
    val propertyName = if (nullable) "nullable$name" else name.replaceFirstChar { it.lowercaseChar() }
    val classifier = name.replace("MapEntry", "Map.Entry")
    val projections = if (arity > 0) List(arity) { "*" }.joinToString(", ", "<", ">") else ""
    val suffix = if (nullable) "?" else ""
    return FirProperty(
        "${propertyName}Type", firTypeName, "The FIR type for `$classifier$projections$suffix`.",
        code("%L.%M(%L)::%M", classId, constructClassLikeType, arguments, member("asKcmlFirType"))
    )
}

internal val builtinFirTypes = FirInterface(
    ClassName(firApiPackage, "BuiltinFirTypes"),
    "Common Kotlin types. Generic entries are star-projected; use [FirType.withTypeArguments] to specialize them. " +
        "Types are non-null unless named otherwise. Availability still depends on the compilation target and dependencies.",
    properties = buildList {
        addAll(listOf("Any", "Nothing", "Unit", "String", "CharSequence", "Number", "Throwable", "Annotation", "Cloneable")
            .map { builtinType(it) })
        add(builtinType("Any", nullable = true))
        add(builtinType("Nothing", nullable = true))
        for ((element, arrayMap) in listOf(
            listOf("Boolean", "Char", "Byte", "Short", "Int", "Long", "Float", "Double") to "primitiveArrayTypeByElementType",
            listOf("UByte", "UShort", "UInt", "ULong") to "unsignedArrayTypeByElementType"
        )) {
            for (name in element) {
                add(builtinType(name))
                add(builtinType("${name}Array", code("%T.%N.getValue(%T.%N)", standardClassIds, arrayMap, standardClassIds, name)))
            }
        }
        addAll(listOf(
            "Array", "Comparable", "Enum", "EnumEntries", "Function", "Result", "Sequence", "Iterable", "Iterator",
            "Collection", "List", "ListIterator", "Set", "MutableIterable", "MutableIterator", "MutableCollection",
            "MutableList", "MutableListIterator", "MutableSet", "KClass", "KCallable", "KFunction", "KProperty",
            "Continuation"
        ).map { builtinType(it, arity = 1) })
        addAll(listOf("Map", "MapEntry", "MutableMap", "MutableMapEntry").map { builtinType(it, arity = 2) })
        addAll(listOf("IntRange", "LongRange", "CharRange", "KType", "CoroutineContext").map { builtinType(it) })
    }
)

private val firType = FirNode(
    "FirType", typeRef("ConeKotlinType"), "A semantic FIR type, distinct from a syntax-level type reference.",
    parameter = "delegate", wrapperName = "K2TypeDelegate", dispatch = member("wrapK2FirType"),
    compareByIdentity = false, extraParents = listOf(element("FirTypeProjection")),
    properties = listOf(
        FirProperty("isMarkedNullable", BOOLEAN, "Whether the type is explicitly marked nullable. This is not a subtyping check.",
            code("delegate.%M", MemberName("org.jetbrains.kotlin.fir.types", "isMarkedNullable"))),
        FirProperty("typeArguments", firProjections, "Type arguments in declaration order, including stars.",
            code("delegate.typeArguments.map { it.%M() }", member("asKcmlFirTypeProjection")),
            defaultGetter = code("emptyList()")),
        FirProperty("isArray", BOOLEAN, "Whether this is a Kotlin array, including nullable, primitive, and unsigned arrays.",
            code("delegate.%M()", member("isKcmlArrayType"))),
        FirProperty("isStarProjected", BOOLEAN, "Whether any direct type argument is a star projection.",
            code("typeArguments.any { it == %T.Star }", element("FirTypeProjection")),
            defaultGetter = code("typeArguments.any { it == %T.Star }", element("FirTypeProjection")))
    ),
    functions = listOf(
        FirFunction("nullable", firTypeName, "Returns this type with nullable outer nullability, leaving type arguments unchanged.",
            code("delegate.%M(true).%M()", member("withKcmlNullability"), member("asKcmlFirType"))),
        FirFunction("nonnull", firTypeName, "Removes outer nullability without changing type arguments. For a type parameter, this does not create a definitely non-null type such as `T & Any`.",
            code("delegate.%M(false).%M()", member("withKcmlNullability"), member("asKcmlFirType"))),
        FirFunction("array", firTypeName, "Wraps this type in a non-null generic [Array], preserving element nullability. Always adds a dimension, even to an existing array.",
            code("delegate.%M(createPrimitiveArrayTypeIfPossible = false).%M()",
                MemberName("org.jetbrains.kotlin.fir.types", "createArrayType"), member("asKcmlFirType"))),
        FirFunction("arrayType", firTypeName, "Returns this type unchanged if it is already an array, otherwise wraps it with [array].",
            code("if (isArray) this else array()"), hasDefault = true),
        FirFunction("elementType", firTypeName.copy(nullable = true),
            "Returns the immediate array element type, `Any?` for `Array<*>`, or `null` if no array element type is available. Use [typeArguments] to inspect an explicit projection.",
            code("delegate.%M()?.%M()", member("kcmlArrayElementType"), member("asKcmlFirType"))),
        FirFunction("starProjected", firTypeName, "Replaces all direct type arguments with stars without changing outer nullability.",
            code("if (typeArguments.all { it == %T.Star }) this else withTypeArguments(typeArguments.map { %T.Star })",
                element("FirTypeProjection"), element("FirTypeProjection")), hasDefault = true),
        FirFunction("withTypeArguments", firTypeName,
            "Replaces the direct type arguments without changing the classifier or outer nullability. The number of argument slots must stay the same; callers must respect variance and bounds.",
            code("delegate.%M(arguments).%M()", member("withKcmlTypeArguments"), member("asKcmlFirType")),
            parameters = listOf(ParameterSpec.builder("arguments", firProjections).build()))
    )
)

private fun semanticType(name: String, compilerName: String, doc: String, vararg properties: FirProperty) =
    FirNode(name, typeRef(compilerName), doc, firType, parameter = "type", properties = properties.toList())

private fun wrappedType(name: String, doc: String, expression: String = "delegate.$name", nullable: Boolean = false) =
    FirProperty(name, firType.api.type.copy(nullable = nullable), doc,
        code("%L%L%M()", expression, if (nullable) "?." else ".", member("asKcmlFirType")))

internal val firTypes = listOf(
    firType,
    semanticType("FirErrorType", "ConeErrorType", "A type representing a compiler error.",
        FirProperty("reason", STRING, "The diagnostic reason.", code("delegate.diagnostic.reason"))),
    semanticType("FirClassLikeType", "ConeClassLikeType", "A type referring to a class or type alias.",
        FirProperty("classId", ClassName(firApiPackage, "FirClassId"), "Identifier of the referenced classifier.",
            code("delegate.lookupTag.classId.%M()", MemberName("dev.karmakrafts.kcml.fir.k2", "asKcmlFirClassId")))),
    semanticType("FirTypeParameterType", "ConeTypeParameterType", "A reference to a declared type parameter.",
        FirProperty("symbol", ClassName(firApiPackage, "FirSymbol"), "Identity of the referenced type parameter.",
            code("delegate.lookupTag.%M.%M()", MemberName("org.jetbrains.kotlin.fir.resolve", "typeParameterSymbol"),
                member("asKcmlFirSymbol")))),
    semanticType("FirFlexibleType", "ConeFlexibleType", "A type with lower and upper bounds, such as a platform type.",
        wrappedType("lowerBound", "The lower bound."), wrappedType("upperBound", "The upper bound.")),
    semanticType("FirDefinitelyNotNullType", "ConeDefinitelyNotNullType", "A type narrowed to exclude null, such as `T & Any`.",
        wrappedType("original", "The underlying type before narrowing.")),
    semanticType("FirIntersectionType", "ConeIntersectionType", "A type that satisfies all of its component types.",
        FirProperty("intersectedTypes", list(firType.api.type), "The component types.",
            code("delegate.intersectedTypes.map { it.%M() }", member("asKcmlFirType")))),
    semanticType("FirUnionType", "ConeUnionType", "A primary type with additional error types from the compiler.",
        wrappedType("primaryType", "The primary type."),
        FirProperty("richErrorTypes", list(firType.api.type), "The attached error types.",
            code("delegate.richErrorTypes.map { it.%M() }", member("asKcmlFirType")))),
    semanticType("FirCapturedType", "ConeCapturedType", "A type captured from a use-site projection.",
        FirProperty("projection", element("FirTypeProjection"), "The captured projection.",
            code("delegate.constructor.projection.%M()", member("asKcmlFirTypeProjection"))),
        wrappedType("lowerType", "The lower bound, when one exists.", "delegate.constructor.lowerType", nullable = true))
)