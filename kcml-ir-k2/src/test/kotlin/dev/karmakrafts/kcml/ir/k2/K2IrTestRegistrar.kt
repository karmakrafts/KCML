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

package dev.karmakrafts.kcml.ir.k2

import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.api.ir.IrFactory
import dev.karmakrafts.kcml.api.ir.IrParameter
import dev.karmakrafts.kcml.api.ir.IrParameterKind
import dev.karmakrafts.kcml.api.ir.IrVisitor
import dev.karmakrafts.kcml.api.ir.element.IrBlockBody
import dev.karmakrafts.kcml.api.ir.element.IrCall
import dev.karmakrafts.kcml.api.ir.element.IrClass
import dev.karmakrafts.kcml.api.ir.element.IrConstant
import dev.karmakrafts.kcml.api.ir.element.IrConstructor
import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrExpressionBody
import dev.karmakrafts.kcml.api.ir.element.IrFile
import dev.karmakrafts.kcml.api.ir.element.IrFunction
import dev.karmakrafts.kcml.api.ir.element.IrProperty
import dev.karmakrafts.kcml.api.ir.element.IrTypeAlias
import dev.karmakrafts.kcml.api.ir.element.IrTypeArgument
import dev.karmakrafts.kcml.api.ir.element.IrTypeParameter
import dev.karmakrafts.kcml.api.ir.element.IrVariance
import dev.karmakrafts.kcml.api.ir.element.descendants
import dev.karmakrafts.kcml.ir.k2.element.asK2IrElement
import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCompilerApi::class)
class K2IrTestRegistrar : CompilerPluginRegistrar() {
    override val supportsK2: Boolean = true
    override val pluginId: String = "kcml.ir.integration-test"

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        IrGenerationExtension.registerExtension(object : IrGenerationExtension {
            override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
                pluginContext.withKcmlIrApi { rewrite(moduleFragment, pluginContext) }
            }
        })
    }

    private fun rewrite(module: IrModuleFragment, context: IrPluginContext) {
        val factory = IrApi.factory
        val wrapped = module.asKcmlIrModule(context.irBuiltIns)
        assertSame(module, wrapped.asK2IrElement())
        val file = wrapped.files.single()
        val box = file.declarations.filterIsInstance<IrClass>().single { it.name == "Box" }
        assertEquals(box, factory.findClass(file, "fixture", "Box")?.owner)
        val sourceFinder = factory.getFinderForSource(file)
        assertEquals(box.symbol, sourceFinder.findClassifier("fixture", "Box"))
        assertEquals(
            IrApi.builtinTypes.intType.classifier, factory.builtInsFinder.findClass("kotlin", "Int")
        )
        val generated = file.declarations.filterIsInstance<IrFunction>().single { it.name == "generated" }
        assertEquals(generated.symbol, factory.findTopLevelFunctions(file, "fixture", "generated").single())
        val result = box.declarations.filterIsInstance<IrFunction>().single { it.name == "result" }
        val constructor = box.declarations.filterIsInstance<IrConstructor>().single()
        assertEquals(constructor, sourceFinder.findConstructors("fixture", "Box").single().owner)
        val seed =
            assertNotNull(box.declarations.filterIsInstance<IrProperty>().single { it.name == "seed" }.backingField)
        val int = IrApi.builtinTypes.intType
        val read = factory.createFunction(box, "readSeed", int, listOf(IrParameter("ignored", int)))
        assertEquals(box, read.parent)
        assertEquals(read, read.symbol.owner)
        val (receiver, regular) = read.parameters
        assertEquals(IrParameterKind.DISPATCH_RECEIVER, receiver.kind)
        assertEquals(IrParameterKind.REGULAR, regular.kind)
        assertFailsWith<IllegalArgumentException> { factory.createCall(constructor.symbol, emptyList()) }
        assertFailsWith<IllegalArgumentException> { factory.createCall(constructor.symbol, listOf(null)) }
        assertFailsWith<IllegalArgumentException> { factory.createGetField(seed) }
        val seedRead = factory.createGetField(seed, factory.createGetValue(receiver))
        val readBody = assertIs<IrBlockBody>(factory.createBlockBody(emptyList()))
        read.body = readBody
        readBody.statements = listOf(factory.createReturn(read, seedRead))
        val readCall = factory.createCall(
            read.symbol, listOf(factory.createGetValue(result.parameters.single()), factory.createConstant(0))
        )
        result.body = factory.createBlockBody(listOf(factory.createReturn(result, readCall)))
        val instance = factory.createCall(constructor.symbol, listOf(factory.createConstant(42)))
        val resultCall = factory.createCall(result.symbol, listOf(instance))
        generated.body = factory.createBlockBody(listOf(factory.createReturn(generated, resultCall)))

        val rewritten = file.declarations.filterIsInstance<IrFunction>().single { it.name == "rewritten" }
        factory.transformExpressions(rewritten) { expression ->
            if (expression is IrConstant && expression.value == 2) factory.createConstant(40) else expression
        }
        factory.transformExpressions(factory.createConstant(2)) {
            error("transformExpressions must not visit its root")
        }

        val functions = file.declarations.filterIsInstance<IrFunction>()
        val (mixed, all) = functions.single { it.name == "projectedTypes" }.parameters.map { it.type }
        assertTrue(mixed.isStarProjected)
        assertEquals(all, mixed.starProjected())
        assertTrue(mixed.starProjected().isNullable)
        assertEquals(mixed.classifier, mixed.starProjected().classifier)
        assertSame(all, all.starProjected())
        assertEquals(IrTypeArgument.Star, mixed.typeArguments.last())
        verifyGenerics(file, factory)

        val transformed = functions.single { it.name == "transformed" }
        val decimal = functions.single { it.name == "decimal" }
        rewriteWithVisitor(factory, transformed, decimal)

        val initialized = assertNotNull(
            file.declarations.filterIsInstance<IrProperty>().single { it.name == "initialized" }.backingField
        )
        initialized.initializer = null
        assertNull(initialized.initializer)
        initialized.initializer = factory.createConstant(53)
    }


    private fun verifyGenerics(file: IrFile, factory: IrFactory) {
        val functions = file.declarations.filterIsInstance<IrFunction>()
        val holder = file.declarations.filterIsInstance<IrClass>().single { it.name == "Holder" }
        val holderParameter = holder.typeParameters.single()
        assertEquals(IrVariance.OUT, holderParameter.variance)
        assertEquals(holderParameter, holderParameter.symbol.owner)
        assertEquals(listOf(holderParameter), holder.defaultType.typeParameters)
        assertNull(holder.defaultType.typeParameter)
        assertEquals(
            holderParameter,
            assertIs<IrTypeArgument.Projection>(holder.defaultType.typeArguments.single()).type.typeParameter
        )

        val string = IrApi.builtinTypes.stringType
        val concrete = holder.defaultType.nullable().withTypeArguments(listOf(IrTypeArgument.Projection(string)))
        assertTrue(concrete.isNullable)
        assertEquals(holder.symbol, concrete.classifier)
        assertEquals(listOf(IrTypeArgument.Projection(string)), concrete.typeArguments)
        assertNull(string.typeParameter)
        assertFailsWith<IllegalArgumentException> { holder.defaultType.withTypeArguments(emptyList()) }
        assertFailsWith<IllegalArgumentException> { string.withTypeArguments(concrete.typeArguments) }

        val inner = functions.single { it.name == "innerType" }.parameters.single().type
        assertEquals(listOf("U", "T"), inner.typeParameters.map { it.name })
        assertEquals(1, assertIs<IrClass>(inner.classifier?.owner).typeParameters.size)
        assertEquals(listOf(IrApi.builtinTypes.intType, string), inner.typeArguments.map {
            assertIs<IrTypeArgument.Projection>(it).type
        })

        val generic = functions.single { it.name == "generic" }
        val (t, u) = generic.typeParameters
        assertEquals(listOf(0, 1), generic.typeParameters.map { it.index })
        assertTrue(t.isReified)
        assertFalse(u.isReified)
        assertEquals(t, u.upperBounds.single().typeParameter)
        assertEquals(u, generic.parameters.single().type.typeParameter)
        assertEquals(string.nullable().array(), generic.returnType.substitute(mapOf(t to string)))
        assertEquals(generic.returnType, generic.returnType.substitute(mapOf(holderParameter to string)))
        val visited = mutableListOf<IrTypeParameter>()
        object : IrVisitor {
            override fun visitTypeParameter(element: IrTypeParameter) {
                visited += element
            }
        }.reduce(generic)
        assertEquals(listOf(t, u), visited)

        val alias = file.declarations.filterIsInstance<IrTypeAlias>().single()
        val aliasParameter = alias.typeParameters.single()
        val aliasedArray = assertIs<IrTypeArgument.Projection>(alias.expandedType.typeArguments.single()).type
        assertEquals(aliasParameter, aliasedArray.elementType()?.typeParameter)
        val identity = file.declarations.filterIsInstance<IrProperty>().single { it.name == "identity" }
        val getter = assertNotNull(identity.getter)
        assertEquals(getter.typeParameters.single(), getter.returnType.typeParameter)
        val (input, output) = functions.single { it.name == "projections" }.parameters.map { it.type }
        assertEquals(IrTypeArgument.Projection(string, IrVariance.IN), input.typeArguments.single())
        assertEquals(IrVariance.OUT, assertIs<IrTypeArgument.Projection>(output.typeArguments.single()).variance)
        assertEquals(input, output.withTypeArguments(input.typeArguments))

        val calls = functions.single { it.name == "genericCalls" }.descendants().filterIsInstance<IrCall>().toList()
        val genericCall = calls.single { it.target == generic.symbol }
        val constructorCall = calls.single { it.target.owner?.parent == holder && it.target.owner?.name == "<init>" }
        assertEquals(listOf(string), constructorCall.typeArguments)
        assertEquals(concrete, constructorCall.type.nullable())
        constructorCall.type = holder.defaultType.withTypeArguments(concrete.typeArguments)
        val original = genericCall.typeArguments
        assertEquals(listOf(string, string), original)
        assertFailsWith<IllegalArgumentException> { genericCall.typeArguments = listOf(string) }
        assertEquals(original, genericCall.typeArguments)
        genericCall.typeArguments = listOf(null, string)
        assertNull(genericCall.typeArguments.first())
        genericCall.typeArguments = original
    }

    private fun rewriteWithVisitor(factory: IrFactory, transformed: IrFunction, decimal: IrFunction) {
        val call = factory.createCall(decimal.symbol, listOf(factory.createConstant(2), factory.createConstant(3)))
        val arguments = listOf(factory.createConstant(4), factory.createConstant(1))
        call.arguments = arguments
        assertEquals(arguments, call.arguments)
        val extra = factory.createConstant(9)
        assertFailsWith<IllegalArgumentException> { call.arguments = listOf(extra) }
        assertEquals(arguments, call.arguments)
        assertFailsWith<IllegalArgumentException> { call.arguments = arguments + extra }
        assertEquals(arguments, call.arguments)

        val visits = mutableListOf<String>()
        val visitor = object : IrVisitor {
            override fun visitConstant(element: IrConstant) {
                visits += "constant ${element.value}"
            }

            override fun visitExpression(element: IrExpression) {
                val visitedCall = assertIs<IrCall>(element)
                visits += "call"
                visitedCall.arguments = listOf(visitedCall.arguments[1], factory.createConstant(7))
            }
        }
        visitor.reduce(call)
        assertEquals(listOf("call", "constant 1", "constant 7"), visits)

        val body = assertIs<IrExpressionBody>(factory.createExpressionBody(factory.createConstant(-1)))
        body.expression = call
        transformed.body = factory.createBlockBody(listOf(factory.createReturn(transformed, body.expression)))
    }
}