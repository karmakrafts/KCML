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

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.TypeVariableName
import com.squareup.kotlinpoet.UNIT
import dev.karmakrafts.kcml.gradle.ir.IrNames
import dev.karmakrafts.kcml.gradle.ir.IrNames.builtinIrTypes
import dev.karmakrafts.kcml.gradle.ir.IrNames.compilerBuiltIns
import dev.karmakrafts.kcml.gradle.ir.IrNames.irType
import dev.karmakrafts.kcml.gradle.ir.IrNode
import dev.karmakrafts.kcml.gradle.ir.builtinTypes
import dev.karmakrafts.kcml.gradle.ir.irNodes
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import javax.inject.Inject

abstract class GenerateIrSources : DefaultTask() {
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

private val nodesByName: Map<String, IrNode> = irNodes.associateBy { it.name }
private val root: IrNode = nodesByName.getValue("IrElement")
private val tree: List<IrNode> = irNodes.filter { it.compilerType != null }
private val branches: Set<String> = tree.flatMapTo(mutableSetOf()) { it.parents.toList() }

private fun IrNode.inheritsProperty(name: String): Boolean = parents.any { parentName ->
    val parent = nodesByName.getValue(parentName)
    parent.properties.any { it.name == name } || parent.inheritsProperty(name)
}

private fun generatedFile(packageName: String, name: String) = FileSpec.builder(packageName, name)
    .indent("    ")
    .addFileComment("Generated from the KCML IR tree model. Do not edit.")

@CacheableTask
abstract class GenerateIrTreeInterfaces : GenerateIrSources() {
    override fun generateFiles(): List<FileSpec> = irNodes.map { node ->
        val type = TypeSpec.interfaceBuilder(node.apiType).addModifiers(KModifier.PUBLIC).addKdoc("%L", node.doc)
        if (node == root) {
            type.addKdoc("\n\nMutable properties update the underlying IR. Callers must preserve IR types, scopes and ownership.")
        }
        node.parents.forEach { type.addSuperinterface(nodesByName.getValue(it).apiType) }
        node.properties.forEach { property ->
            type.addProperty(
                PropertySpec.builder(property.name, property.type, KModifier.PUBLIC)
                .apply { if (node.inheritsProperty(property.name)) addModifiers(KModifier.OVERRIDE) }
                .mutable(property.setter != null)
                .addKdoc("%L", property.doc)
                .build())
        }
        type.addFunctions(node.functions)
        generatedFile(node.apiType.packageName, node.name).addType(type.build()).build()
    } + generateBuiltinTypes()

    private fun generateBuiltinTypes(): FileSpec {
        val type = TypeSpec.interfaceBuilder(builtinIrTypes)
            .addModifiers(KModifier.PUBLIC)
            .addKdoc("Common non-null Kotlin types for use in generated IR.")
        builtinTypes.forEach { (property, classifier) ->
            type.addProperty(
                PropertySpec.builder(property, irType, KModifier.PUBLIC)
                    .addKdoc("The IR type for `kotlin.%L`.", classifier)
                    .build()
            )
        }
        return generatedFile(builtinIrTypes.packageName, builtinIrTypes.simpleName).addType(type.build()).build()
    }
}

@CacheableTask
abstract class GenerateIrTransformerInterfaces : GenerateIrSources() {
    override fun generateFiles(): List<FileSpec> = listOf(generateReducer(), generateVisitor())

    private fun generateReducer(): FileSpec {
        val result = TypeVariableName("T")
        val reducer =
            TypeSpec.interfaceBuilder(IrNames.irReducer).addModifiers(KModifier.PUBLIC).addTypeVariable(result).addKdoc(
                """
                Typed hooks for collecting values from IR. Each specialized hook defaults to its primary parent hook.
                Implement [visitElement] for the default value of a node and [aggregate] to combine values.

                @param T The type of each node's result and of the accumulated result.
            """.trimIndent()
            ).addFunction(
                FunSpec.builder("aggregate")
                    .addModifiers(KModifier.PUBLIC, KModifier.ABSTRACT)
                    .addKdoc("Combines the accumulated [left] value with the next node's [right] value.")
                    .addParameter("left", result)
                    .addParameter("right", result)
                    .returns(result)
                    .build()
            ).addFunction(
                FunSpec.builder("reduce").addModifiers(KModifier.PUBLIC).addKdoc(
                        "Reduces [root] and its descendants in depth-first pre-order, starting with the root's value.\n" + "If [root] has no children, returns its value without calling [aggregate]."
                    ).addParameter("root", root.apiType).returns(result).addStatement(
                        "return root.%M().fold(visit(root)) { value, element -> aggregate(value, visit(element)) }",
                        IrNames.descendants
                    ).build()
            ).addFunction(dispatch(result)).addFunctions(hooks(result))
        return generatedFile(IrNames.irApiPackage, IrNames.irReducer.simpleName).addType(reducer.build()).build()
    }

    private fun generateVisitor(): FileSpec {
        val visitor = TypeSpec.interfaceBuilder(IrNames.irVisitor)
            .addModifiers(KModifier.PUBLIC)
            .addSuperinterface(IrNames.irReducer.parameterizedBy(UNIT))
            .addKdoc("Visits IR nodes without accumulating a result. Use [IrReducer.reduce] to visit a whole subtree.")
            .addFunction(
                FunSpec.builder("visitElement")
                    .addModifiers(KModifier.OVERRIDE)
                    .addKdoc("Default hook for [element]. Does nothing unless overridden.")
                    .addParameter("element", root.apiType)
                    .addStatement("return Unit")
                    .build()
            )
            .addFunction(
                FunSpec.builder("aggregate")
                    .addModifiers(KModifier.OVERRIDE)
                    .addKdoc("Discards the accumulated [left] and next node's [right] values; the visitor does not collect results.")
                    .addParameter("left", UNIT)
                    .addParameter("right", UNIT)
                    .addStatement("return Unit")
                    .build()
            )
        return generatedFile(IrNames.irApiPackage, IrNames.irVisitor.simpleName).addType(visitor.build()).build()
    }

    private fun dispatch(result: TypeName): FunSpec {
        val dispatch = FunSpec.builder("visit")
            .addModifiers(KModifier.PUBLIC)
            .addKdoc("Returns the result of dispatching [element] to its most specific hook without walking its children.")
            .addParameter("element", root.apiType)
            .returns(result)
            .beginControlFlow("return when (element)")
        tree.asReversed().filterNot { it == root }.forEach { node ->
            dispatch.addStatement("is %T -> %N(element)", node.apiType, node.visitName)
        }
        return dispatch.addStatement("else -> %N(element)", root.visitName).endControlFlow().build()
    }

    private fun hooks(result: TypeName): List<FunSpec> = tree.map { node ->
        FunSpec.builder(node.visitName)
            .addModifiers(KModifier.PUBLIC)
            .addParameter("element", node.apiType)
            .returns(result)
            .apply {
                val parent = node.parents.firstOrNull()?.let(nodesByName::getValue)
                if (parent == null) {
                    addKdoc(
                        "Returns the default result for [element]. [visit] calls this directly when no specialized hook matches;\n" + "specialized hooks can also delegate to it through their parent hooks."
                    )
                    addModifiers(KModifier.ABSTRACT)
                }
                else {
                    addKdoc(
                        "Returns the result for [element] as [%L]. By default, delegates to [%L].",
                        node.name,
                        parent.visitName
                    )
                    addStatement("return %N(element)", parent.visitName)
                }
            }
            .build()
    }
}

@CacheableTask
abstract class GenerateK2IrTree : GenerateIrSources() {
    override fun generateFiles(): List<FileSpec> {
        val files = tree.filterNot { it == root }.map(::generateWrapper) + generateBuiltinTypes()
        val dispatch = FunSpec.builder("wrapK2IrElement")
            .addModifiers(KModifier.INTERNAL)
            .receiver(checkNotNull(root.compilerType))
            .addParameter("builtIns", compilerBuiltIns)
            .returns(root.apiType)
            .beginControlFlow("return when (this)")
        tree.asReversed().filterNot { it == root }.forEach { node ->
            val types = node.compilerDispatchTypes.ifEmpty { listOf(checkNotNull(node.compilerUsage)) }
            types.forEach { dispatch.addStatement("is %T -> %T(this, builtIns)", it, node.wrapper) }
        }
        dispatch.addStatement("else -> %T(this, builtIns)", root.wrapper).endControlFlow()
        return files + generatedFile(IrNames.k2IrElementPackage, "K2IrTree").aliasApiType(root.apiType)
            .addFunction(dispatch.build())
            .build()
    }

    private fun generateBuiltinTypes(): FileSpec {
        val name = IrNames.k2BuiltinIrTypes
        val type = TypeSpec.classBuilder(name)
            .addModifiers(KModifier.INTERNAL)
            .primaryConstructor(FunSpec.constructorBuilder().addParameter("delegate", compilerBuiltIns).build())
            .addProperty(
                PropertySpec.builder("delegate", compilerBuiltIns, KModifier.PRIVATE).initializer("delegate").build()
            )
            .addSuperinterface(builtinIrTypes)
        builtinTypes.keys.forEach { property ->
            type.addProperty(
                PropertySpec.builder(property, irType, KModifier.OVERRIDE).getter(
                        FunSpec.getterBuilder()
                            .addStatement("return delegate.%N.%M(delegate)", property, IrNames.wrapType)
                            .build()
                    ).build()
            )
        }
        return generatedFile(name.packageName, name.simpleName).addType(type.build()).build()
    }

    private fun generateWrapper(node: IrNode): FileSpec {
        val compilerType = checkNotNull(node.compilerType)
        val compilerUsage = checkNotNull(node.compilerUsage)
        val delegateType = if (node.name in branches) TypeVariableName("T", compilerUsage) else compilerUsage
        val parent = nodesByName.getValue(node.parents.first())
        val type = TypeSpec.classBuilder(node.wrapper)
            .addModifiers(KModifier.INTERNAL)
            .primaryConstructor(
                FunSpec.constructorBuilder()
                    .addParameter("delegate", delegateType)
                    .addParameter("builtIns", compilerBuiltIns)
                    .build()
            )
            .superclass(parent.wrapper.parameterizedBy(delegateType))
            .addSuperclassConstructorParameter("delegate")
            .addSuperclassConstructorParameter("builtIns")
            .addSuperinterface(node.apiType)
        if (delegateType is TypeVariableName) type.addModifiers(KModifier.OPEN).addTypeVariable(delegateType)

        val extraProperties = node.parents.drop(1).flatMap { nodesByName.getValue(it).properties }
        (node.properties + extraProperties).distinctBy { it.name }.forEach { property ->
            type.addProperty(
                PropertySpec.builder(property.name, property.type, KModifier.OVERRIDE)
                .getter(FunSpec.getterBuilder().addStatement("return %L", checkNotNull(property.getter)).build())
                .mutable(property.setter != null)
                .apply {
                    property.setter?.let { setter ->
                        setter(
                            FunSpec.setterBuilder()
                                .addParameter("value", property.type)
                                .addCode("%L\n", setter)
                                .build()
                        )
                    }
                }
                .build())
        }
        return generatedFile(IrNames.k2IrElementPackage, node.wrapper.simpleName).apply {
            if (node.name == compilerType.simpleName) aliasApiType(node.apiType)
            when (node.name) {
                "IrBlockBody" -> aliasApiType(nodesByName.getValue("IrStatement").apiType)
                "IrFunctionAccess", "IrExpressionBody", "IrReturn", "IrVariable" -> aliasApiType(
                    nodesByName.getValue(
                        "IrExpression"
                    ).apiType
                )

                "IrFunction" -> aliasApiType(nodesByName.getValue("IrBody").apiType)
            }
        }.addType(type.build()).build()
    }

    private fun FileSpec.Builder.aliasApiType(type: ClassName): FileSpec.Builder =
        addAliasedImport(type, "Kcml${type.simpleName}")
}