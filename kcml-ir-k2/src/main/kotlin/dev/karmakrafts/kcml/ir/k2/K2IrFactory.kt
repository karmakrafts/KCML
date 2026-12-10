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

import dev.karmakrafts.kcml.api.ir.IrBuiltinType
import dev.karmakrafts.kcml.api.ir.IrFactory
import dev.karmakrafts.kcml.api.ir.IrParameter
import dev.karmakrafts.kcml.api.ir.element.IrBody
import dev.karmakrafts.kcml.api.ir.element.IrCall
import dev.karmakrafts.kcml.api.ir.element.IrConstant
import dev.karmakrafts.kcml.api.ir.element.IrElement
import dev.karmakrafts.kcml.api.ir.element.IrSymbol
import dev.karmakrafts.kcml.api.ir.element.IrType
import dev.karmakrafts.kcml.ir.k2.element.asK2IrElement
import dev.karmakrafts.kcml.ir.k2.element.asK2IrSymbol
import dev.karmakrafts.kcml.ir.k2.element.asK2IrType
import dev.karmakrafts.kcml.ir.k2.element.asKcmlIrElement
import dev.karmakrafts.kcml.ir.k2.element.asKcmlIrSymbol
import dev.karmakrafts.kcml.ir.k2.element.asKcmlIrType
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.IrStatement
import org.jetbrains.kotlin.ir.UNDEFINED_OFFSET
import org.jetbrains.kotlin.ir.builders.declarations.addValueParameter
import org.jetbrains.kotlin.ir.builders.declarations.buildFun
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrDeclarationContainer
import org.jetbrains.kotlin.ir.declarations.IrField
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrFunction
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrValueDeclaration
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.impl.IrCallImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrConstImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrConstructorCallImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrGetFieldImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrGetValueImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrReturnImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrSetFieldImpl
import org.jetbrains.kotlin.ir.symbols.IrConstructorSymbol
import org.jetbrains.kotlin.ir.symbols.IrFunctionSymbol
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.util.copyTo
import org.jetbrains.kotlin.ir.util.hasDefaultValue
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import dev.karmakrafts.kcml.api.ir.element.IrDeclarationContainer as KcmlIrDeclarationContainer
import dev.karmakrafts.kcml.api.ir.element.IrExpression as KcmlIrExpression
import dev.karmakrafts.kcml.api.ir.element.IrField as KcmlIrField
import dev.karmakrafts.kcml.api.ir.element.IrFile as KcmlIrFile
import dev.karmakrafts.kcml.api.ir.element.IrFunction as KcmlIrFunction
import dev.karmakrafts.kcml.api.ir.element.IrStatement as KcmlIrStatement
import dev.karmakrafts.kcml.api.ir.element.IrValueDeclaration as KcmlIrValueDeclaration

@OptIn(UnsafeDuringIrConstructionAPI::class)
internal class K2IrFactory(private val context: IrPluginContext) : IrFactory {
    private val builtIns get() = context.irBuiltIns

    override fun builtinType(type: IrBuiltinType): IrType = with(builtIns) {
        when (type) {
            IrBuiltinType.ANY -> anyType
            IrBuiltinType.NOTHING -> nothingType
            IrBuiltinType.UNIT -> unitType
            IrBuiltinType.BOOLEAN -> booleanType
            IrBuiltinType.CHAR -> charType
            IrBuiltinType.BYTE -> byteType
            IrBuiltinType.SHORT -> shortType
            IrBuiltinType.INT -> intType
            IrBuiltinType.LONG -> longType
            IrBuiltinType.FLOAT -> floatType
            IrBuiltinType.DOUBLE -> doubleType
            IrBuiltinType.STRING -> stringType
        }.asKcmlIrType(builtIns)
    }

    override fun findClass(fromFile: KcmlIrFile, packageName: String, relativeName: String): IrSymbol? =
        context.finderForSource(fromFile.requireElement<IrFile>())
            .findClass(ClassId(qualifiedName(packageName, allowRoot = true), qualifiedName(relativeName), false))
            ?.asKcmlIrSymbol(builtIns)

    override fun findTopLevelFunctions(fromFile: KcmlIrFile, packageName: String, name: String): List<IrSymbol> =
        context.finderForSource(fromFile.requireElement<IrFile>())
            .findFunctions(CallableId(qualifiedName(packageName, allowRoot = true), identifier(name)))
            .map { it.asKcmlIrSymbol(builtIns) }

    override fun createFunction(
        owner: KcmlIrDeclarationContainer, name: String, returnType: IrType, parameters: List<IrParameter>
    ): KcmlIrFunction {
        val parent = owner.requireElement<IrDeclarationContainer>()
        require(parent is IrFile || parent is IrClass) { "Expected a K2 IR file or class" }
        val receiver = if (parent is IrClass) {
            requireNotNull(parent.thisReceiver) { "Class does not have an instance receiver" }
        }
        else null
        require(parameters.map { it.name }.toSet().size == parameters.size) { "Duplicate parameter name" }
        val function = context.irFactory.buildFun {
            this.name = identifier(name)
            this.returnType = returnType.asK2IrType()
            visibility = DescriptorVisibilities.PRIVATE
        }
        function.parent = parent
        if (receiver != null) {
            function.parameters =
                listOf(receiver.copyTo(function, type = receiver.type, kind = IrParameterKind.DispatchReceiver))
        }
        for ((val paramName = name, val paramType = type) in parameters) {
            function.addValueParameter(identifier(paramName), paramType.asK2IrType())
        }
        parent.declarations.add(function)
        return function.asKcmlIrElement(builtIns) as KcmlIrFunction
    }

    override fun createBlockBody(statements: List<KcmlIrStatement>): IrBody =
        context.irFactory.createBlockBody(UNDEFINED_OFFSET, UNDEFINED_OFFSET).apply {
            this.statements.addAll(statements.map { it.requireElement<IrStatement>() })
        }.asKcmlIrElement(builtIns) as IrBody

    override fun createExpressionBody(expression: KcmlIrExpression): IrBody {
        val node = expression.requireElement<IrExpression>()
        return context.irFactory.createExpressionBody(node.startOffset, node.endOffset, node)
            .asKcmlIrElement(builtIns) as IrBody
    }

    override fun createConstant(value: Any?): IrConstant = with(context.irBuiltIns) {
        val offset = UNDEFINED_OFFSET
        when (value) {
            null -> IrConstImpl.constNull(offset, offset, nothingNType)
            is Boolean -> IrConstImpl.boolean(offset, offset, booleanType, value)
            is Char -> IrConstImpl.char(offset, offset, charType, value)
            is Byte -> IrConstImpl.byte(offset, offset, byteType, value)
            is Short -> IrConstImpl.short(offset, offset, shortType, value)
            is Int -> IrConstImpl.int(offset, offset, intType, value)
            is Long -> IrConstImpl.long(offset, offset, longType, value)
            is Float -> IrConstImpl.float(offset, offset, floatType, value)
            is Double -> IrConstImpl.double(offset, offset, doubleType, value)
            is String -> IrConstImpl.string(offset, offset, stringType, value)
            else -> throw IllegalArgumentException("Unsupported IR constant type: ${value::class}")
        }.asKcmlIrElement(builtIns) as IrConstant
    }

    override fun createGetValue(value: KcmlIrValueDeclaration): KcmlIrExpression {
        val declaration = value.requireElement<IrValueDeclaration>()
        return IrGetValueImpl(
            UNDEFINED_OFFSET, UNDEFINED_OFFSET, declaration.type, declaration.symbol
        ).asKcmlIrElement(builtIns) as KcmlIrExpression
    }

    override fun createGetField(field: KcmlIrField, receiver: KcmlIrExpression?): KcmlIrExpression {
        val declaration = field.requireElement<IrField>()
        require(declaration.isStatic == (receiver == null)) { "Only instance fields require a receiver" }
        return IrGetFieldImpl(
            UNDEFINED_OFFSET,
            UNDEFINED_OFFSET,
            declaration.symbol,
            declaration.type,
            receiver?.requireElement<IrExpression>()
        ).asKcmlIrElement(builtIns) as KcmlIrExpression
    }

    override fun createSetField(
        field: KcmlIrField, value: KcmlIrExpression, receiver: KcmlIrExpression?
    ): KcmlIrExpression {
        val declaration = field.requireElement<IrField>()
        require(declaration.isStatic == (receiver == null)) { "Only instance fields require a receiver" }
        return IrSetFieldImpl(
            UNDEFINED_OFFSET,
            UNDEFINED_OFFSET,
            declaration.symbol,
            receiver?.requireElement<IrExpression>(),
            value.requireElement<IrExpression>(),
            context.irBuiltIns.unitType
        ).asKcmlIrElement(builtIns) as KcmlIrExpression
    }

    override fun createReturn(target: KcmlIrFunction, value: KcmlIrExpression): KcmlIrExpression {
        val function = target.requireElement<IrFunction>()
        val expression = value.requireElement<IrExpression>()
        return IrReturnImpl(
            expression.startOffset, expression.endOffset, context.irBuiltIns.nothingType, function.symbol, expression
        ).asKcmlIrElement(builtIns) as KcmlIrExpression
    }

    override fun createCall(
        target: IrSymbol, arguments: List<KcmlIrExpression?>, typeArguments: List<IrType>, resultType: IrType?
    ): IrCall {
        val symbol = target.asK2IrSymbol()
        require(symbol is IrFunctionSymbol && symbol.isBound) { "Expected a bound K2 IR function symbol" }
        val function = symbol.owner
        require(arguments.size == function.parameters.size) { "Expected ${function.parameters.size} call arguments" }
        val ownTypeArguments = function.typeParameters.size
        val typeArgumentCount =
            ownTypeArguments + if (symbol is IrConstructorSymbol) function.parentAsClass.typeParameters.size else 0
        require(typeArguments.size == typeArgumentCount) { "Expected $typeArgumentCount type arguments" }
        val type = resultType?.asK2IrType() ?: function.returnType
        val call = when (symbol) {
            is IrSimpleFunctionSymbol -> IrCallImpl(UNDEFINED_OFFSET, UNDEFINED_OFFSET, type, symbol, typeArgumentCount)
            is IrConstructorSymbol -> IrConstructorCallImpl(
                UNDEFINED_OFFSET, UNDEFINED_OFFSET, type, symbol, typeArgumentCount, ownTypeArguments
            )
        }
        arguments.forEachIndexed { index, expression ->
            val parameter = function.parameters[index]
            require(
                expression != null || (parameter.kind == IrParameterKind.Regular && (parameter.varargElementType != null || parameter.hasDefaultValue()))
            ) {
                "Only defaulted or vararg arguments may be omitted"
            }
            call.arguments[index] = expression?.requireElement<IrExpression>()
        }
        typeArguments.forEachIndexed { index, type -> call.typeArguments[index] = type.asK2IrType() }
        return call.asKcmlIrElement(builtIns) as IrCall
    }

    override fun transformExpressions(root: IrElement, transform: (KcmlIrExpression) -> KcmlIrExpression) {
        root.asK2IrElement().transformChildren(K2IrExpressionTransformer(builtIns, transform), null)
    }

    private inline fun <reified T> IrElement.requireElement(): T =
        requireNotNull(asK2IrElement() as? T) { "Expected K2 IR ${T::class.simpleName}" }

    private fun identifier(value: String): Name {
        require(Name.isValidIdentifier(value)) { "Invalid IR identifier: $value" }
        return Name.identifier(value)
    }

    private fun qualifiedName(value: String, allowRoot: Boolean = false): FqName {
        if (allowRoot && value.isEmpty()) return FqName.ROOT
        value.split('.').forEach(::identifier)
        return FqName(value)
    }
}