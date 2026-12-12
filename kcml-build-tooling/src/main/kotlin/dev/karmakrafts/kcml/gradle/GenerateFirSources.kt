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
import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.BOOLEAN
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.INT
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.STAR
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.TypeVariableName
import dev.karmakrafts.kcml.gradle.fir.FirFunction
import dev.karmakrafts.kcml.gradle.fir.FirInterface
import dev.karmakrafts.kcml.gradle.fir.FirNames
import dev.karmakrafts.kcml.gradle.fir.FirNode
import dev.karmakrafts.kcml.gradle.fir.FirProperty
import dev.karmakrafts.kcml.gradle.fir.builtinFirTypes
import dev.karmakrafts.kcml.gradle.fir.firWrappers
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import javax.inject.Inject

abstract class GenerateFirSources : DefaultTask() {
    init {
        group = "codegen"
    }

    @get:OutputDirectory
    abstract val sources: DirectoryProperty

    @get:Inject
    protected abstract val fileSystemOperations: FileSystemOperations

    @TaskAction
    fun generate() {
        val output = sources.get().asFile
        val files = generateFiles()
        fileSystemOperations.delete { delete(output) }
        files.forEach { it.writeGeneratedKotlin(output) }
    }

    protected abstract fun generateFiles(): List<FileSpec>
}

private fun firFile(type: ClassName, name: String = type.simpleName) = FileSpec.builder(type.packageName, name)
    .indent("    ")
    .addFileComment("Generated from the KCML FIR model. Do not edit.")

private fun FirFunction.spec() = FunSpec.builder(name).addParameters(parameters).returns(type)

private val FirNode.compilerDelegate: TypeName
    get() = if (compilerGeneric) compilerType.parameterizedBy(STAR) else compilerType

@CacheableTask
abstract class GenerateFirTreeInterfaces : GenerateFirSources() {
    override fun generateFiles(): List<FileSpec> = firWrappers.map { node ->
        val inheritedProperties = generateSequence(node.parent) { it.parent }.flatMap { it.api.properties.asSequence() }
            .map { it.name }
            .toSet()
        generateInterface(node.api, inheritedProperties)
    } + generateInterface(builtinFirTypes)

    private fun generateInterface(model: FirInterface, inheritedProperties: Set<String> = emptySet()): FileSpec {
        val type = TypeSpec.interfaceBuilder(model.type).addModifiers(KModifier.PUBLIC).addKdoc("%L", model.doc)
        model.parents.forEach { type.addSuperinterface(it) }
        model.properties.forEach { property ->
            val spec = PropertySpec.builder(property.name, property.type, KModifier.PUBLIC).addKdoc("%L", property.doc)
            if (property.name in inheritedProperties) spec.addModifiers(KModifier.OVERRIDE)
            property.defaultGetter?.let { spec.getter(FunSpec.getterBuilder().addStatement("return %L", it).build()) }
            type.addProperty(spec.build())
        }
        model.functions.forEach { function ->
            val spec = function.spec().addModifiers(KModifier.PUBLIC).addKdoc("%L", function.doc)
            if (function.hasDefault) spec.addStatement("return %L", function.implementation)
            else spec.addModifiers(KModifier.ABSTRACT)
            type.addFunction(spec.build())
        }
        return firFile(model.type).addType(type.build()).build()
    }
}

@CacheableTask
abstract class GenerateK2FirTree : GenerateFirSources() {
    override fun generateFiles(): List<FileSpec> = firWrappers.map(::generateWrapper) + generateBuiltinTypes()

    private fun generateBuiltinTypes(): FileSpec {
        val model = builtinFirTypes
        val name = FirNames.k2BuiltinFirTypes
        val type = TypeSpec.classBuilder(name).addModifiers(KModifier.INTERNAL).addSuperinterface(model.type)
        for (property in model.properties) {
            type.addProperty(
                PropertySpec.builder(property.name, property.type, KModifier.OVERRIDE)
                    .delegate("lazy(%L)", checkNotNull(property.getter))
                    .build()
            )
        }
        return firFile(name).addType(type.build()).build()
    }

    private fun generateWrapper(node: FirNode): FileSpec {
        val children = firWrappers.filter { it.parent == node }
        val delegateType: TypeName =
            if (children.isEmpty()) node.compilerDelegate else TypeVariableName("T", node.compilerDelegate)
        val type = TypeSpec.classBuilder(node.wrapper)
            .addModifiers(KModifier.INTERNAL)
            .primaryConstructor(FunSpec.constructorBuilder().addParameter(node.parameter, delegateType).build())
            .addSuperinterface(node.api.type)
        if (delegateType is TypeVariableName) type.addModifiers(KModifier.OPEN).addTypeVariable(delegateType)
        val parent = node.parent
        if (parent == null) {
            type.addProperty(
                PropertySpec.builder("delegate", delegateType, KModifier.INTERNAL)
                    .initializer("%N", node.parameter)
                    .build()
            )
            type.addFunctions(equalityFunctions(node))
        }
        else {
            type.superclass(parent.wrapper.parameterizedBy(delegateType))
                .addSuperclassConstructorParameter("%N", node.parameter)
        }
        node.api.properties.forEach { type.addProperty(generateGetter(it)) }
        node.api.functions.filterNot { it.hasDefault }.forEach { function ->
            type.addFunction(
                function.spec()
                    .addModifiers(KModifier.OVERRIDE)
                    .addStatement("return %L", function.implementation)
                    .build()
            )
        }

        val file = firFile(node.wrapper, node.fileName).addType(type.build())
        // Keep API names readable when the compiler node has the same simple name.
        (listOf(node) + children).forEach {
            if (it.api.type.simpleName == it.compilerType.simpleName) {
                file.addAliasedImport(it.compilerType, "Kotlin${it.compilerType.simpleName}")
            }
        }
        if (children.isNotEmpty() || node.isSymbol) file.addFunction(generateDispatch(node, children))
        if (node.isSymbol) file.addFunction(generateSymbolUnwrap(node, children.isNotEmpty()))
        return file.build()
    }

    private fun generateSymbolUnwrap(node: FirNode, genericWrapper: Boolean): FunSpec = FunSpec.builder("asK2FirSymbol")
        .addModifiers(KModifier.PUBLIC)
        .addKdoc("Returns the compiler symbol, rejecting symbols from other providers.")
        .receiver(node.api.type)
        .returns(node.compilerDelegate)
        .addStatement(
            "require(this is %T) { %S }",
            if (genericWrapper) node.wrapper.parameterizedBy(STAR) else node.wrapper,
            "Expected a K2-backed ${node.api.type.simpleName}"
        )
        .addStatement("return delegate")
        .build()

    private fun generateGetter(property: FirProperty): PropertySpec {
        val getter = FunSpec.getterBuilder().addStatement("return %L", checkNotNull(property.getter))
        property.getterOptIn?.let {
            getter.addAnnotation(
                AnnotationSpec.builder(ClassName("kotlin", "OptIn")).addMember("%T::class", it).build()
            )
        }
        return PropertySpec.builder(property.name, property.type, KModifier.OVERRIDE).getter(getter.build()).build()
    }

    private fun equalityFunctions(node: FirNode): List<FunSpec> = listOf(
        FunSpec.builder("equals")
            .addModifiers(KModifier.FINAL, KModifier.OVERRIDE)
            .addParameter("other", ANY.copy(nullable = true))
            .returns(BOOLEAN)
            .addStatement(
                "return other is %T && delegate %L other.delegate",
                node.wrapper.parameterizedBy(STAR),
                if (node.compareByIdentity) "===" else "=="
            )
            .build(), FunSpec.builder("hashCode").addModifiers(KModifier.FINAL, KModifier.OVERRIDE).returns(INT).apply {
            if (node.compareByIdentity) addStatement(
                "return %T.identityHashCode(delegate)", ClassName("java.lang", "System")
            )
            else addStatement("return delegate.hashCode()")
        }.build()
    )

    private fun generateDispatch(node: FirNode, children: List<FirNode>): FunSpec {
        val dispatch = FunSpec.builder(checkNotNull(node.dispatch).simpleName)
            .addModifiers(if (node.isSymbol) KModifier.PUBLIC else KModifier.INTERNAL)
            .receiver(node.compilerDelegate)
            .returns(node.api.type)
        if (node.isSymbol) dispatch.addKdoc("Wraps the compiler symbol without accessing its declaration.")
        if (children.isEmpty()) return dispatch.addStatement("return %T(this)", node.wrapper).build()
        dispatch.beginControlFlow("return when (this)")
        children.forEach { child ->
            val childDispatch = child.dispatch
            if (childDispatch == null) dispatch.addStatement("is %T -> %T(this)", child.compilerDelegate, child.wrapper)
            else dispatch.addStatement("is %T -> this.%M()", child.compilerDelegate, childDispatch)
        }
        return dispatch.addStatement("else -> %T(this)", node.wrapper).endControlFlow().build()
    }
}