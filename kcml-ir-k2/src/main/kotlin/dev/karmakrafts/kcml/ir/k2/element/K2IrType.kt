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

package dev.karmakrafts.kcml.ir.k2.element

import dev.karmakrafts.kcml.api.ir.element.IrVariance
import dev.karmakrafts.kcml.api.ir.symbol.IrClassifierSymbol
import dev.karmakrafts.kcml.ir.k2.symbol.asK2IrSymbol
import dev.karmakrafts.kcml.ir.k2.symbol.asKcmlIrSymbol
import org.jetbrains.kotlin.ir.IrBuiltIns
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrStarProjection
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.IrTypeArgument
import org.jetbrains.kotlin.ir.types.IrTypeProjection
import org.jetbrains.kotlin.ir.types.IrTypeSubstitutor
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.classifierOrNull
import org.jetbrains.kotlin.ir.types.impl.IrStarProjectionImpl
import org.jetbrains.kotlin.ir.types.impl.buildSimpleType
import org.jetbrains.kotlin.ir.types.impl.makeTypeProjection
import org.jetbrains.kotlin.ir.types.makeNullable
import org.jetbrains.kotlin.ir.types.typeConstructorParameters
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.getArrayElementType
import org.jetbrains.kotlin.ir.util.isNullable
import org.jetbrains.kotlin.types.Variance
import dev.karmakrafts.kcml.api.ir.element.IrType as KcmlIrType
import dev.karmakrafts.kcml.api.ir.element.IrTypeArgument as KcmlIrTypeArgument
import dev.karmakrafts.kcml.api.ir.element.IrTypeParameter as KcmlIrTypeParameter

/** Wraps a compiler IR type and preserves its native equality semantics. */
fun IrType.asKcmlIrType(builtIns: IrBuiltIns): KcmlIrType = K2IrType(this, builtIns)

/** Returns the underlying compiler IR type; rejects types from other providers. */
fun KcmlIrType.asK2IrType(): IrType {
    require(this is K2IrType) { "Expected a type backed by K2 IR" }
    return delegate
}

internal fun Variance.asKcmlIrVariance(): IrVariance = when (this) {
    Variance.INVARIANT -> IrVariance.INVARIANT
    Variance.IN_VARIANCE -> IrVariance.IN
    Variance.OUT_VARIANCE -> IrVariance.OUT
}

private fun IrVariance.asK2Variance(): Variance = when (this) {
    IrVariance.INVARIANT -> Variance.INVARIANT
    IrVariance.IN -> Variance.IN_VARIANCE
    IrVariance.OUT -> Variance.OUT_VARIANCE
}

private fun IrTypeArgument.asKcmlIrTypeArgument(builtIns: IrBuiltIns): KcmlIrTypeArgument = when (this) {
    is IrStarProjection -> KcmlIrTypeArgument.Star
    is IrTypeProjection -> KcmlIrTypeArgument.Projection(type.asKcmlIrType(builtIns), variance.asKcmlIrVariance())
}

private fun KcmlIrTypeArgument.asK2TypeArgument(): IrTypeArgument = when (this) {
    KcmlIrTypeArgument.Star -> IrStarProjectionImpl
    is KcmlIrTypeArgument.Projection -> makeTypeProjection(type.asK2IrType(), variance.asK2Variance())
}

private class K2IrType(val delegate: IrType, private val builtIns: IrBuiltIns) : KcmlIrType {
    private val simpleArguments: List<IrTypeArgument> get() = (delegate as? IrSimpleType)?.arguments.orEmpty()

    override val isNullable: Boolean get() = delegate.isNullable()
    override val isArray: Boolean get() = delegate.classOrNull?.let { it in builtIns.arrays } == true
    override val isStarProjected: Boolean get() = simpleArguments.any { it is IrStarProjection }
    override val classifier: IrClassifierSymbol? get() = delegate.classifierOrNull?.asKcmlIrSymbol(builtIns)
    override val typeParameter: KcmlIrTypeParameter?
        get() = (delegate.classifierOrNull as? IrTypeParameterSymbol)?.asKcmlIrSymbol(builtIns)?.owner
    override val typeArguments: List<KcmlIrTypeArgument> get() = simpleArguments.map { it.asKcmlIrTypeArgument(builtIns) }

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    override val typeParameters: List<KcmlIrTypeParameter>
        get() = delegate.classOrNull?.takeIf { it.isBound }?.owner?.typeConstructorParameters?.map {
            K2IrTypeParameter(
                it, builtIns
            )
        }?.toList().orEmpty()

    override fun nullable(): KcmlIrType = delegate.makeNullable().asKcmlIrType(builtIns)
    override fun array(): KcmlIrType = builtIns.arrayClass.typeWith(delegate).asKcmlIrType(builtIns)
    override fun elementType(): KcmlIrType? =
        if (isArray) delegate.getArrayElementType(builtIns).asKcmlIrType(builtIns) else null

    override fun arrayType(): KcmlIrType = if (isArray) this else array()

    override fun starProjected(): KcmlIrType {
        if (simpleArguments.all { it is IrStarProjection }) return this
        return replaceArguments(List(simpleArguments.size) { IrStarProjectionImpl })
    }

    override fun withTypeArguments(arguments: List<KcmlIrTypeArgument>): KcmlIrType {
        require(arguments.size == simpleArguments.size) { "The replacement must have the same number of type argument slots" }
        return replaceArguments(arguments.map { it.asK2TypeArgument() })
    }

    override fun substitute(arguments: Map<KcmlIrTypeParameter, KcmlIrType>): KcmlIrType {
        if (arguments.isEmpty()) return this
        val substitution = arguments.entries.associate { [parameter, type] ->
            val symbol = parameter.symbol.asK2IrSymbol()
            require(symbol is IrTypeParameterSymbol) { "Expected a type parameter backed by K2 IR" }
            symbol to makeTypeProjection(type.asK2IrType(), Variance.INVARIANT)
        }
        return IrTypeSubstitutor(substitution, allowEmptySubstitution = true).substitute(delegate)
            .asKcmlIrType(builtIns)
    }

    private fun replaceArguments(replacement: List<IrTypeArgument>): KcmlIrType {
        if (replacement.isEmpty()) return this
        val type = delegate as IrSimpleType
        return type.buildSimpleType {
            kotlinType = null
            arguments = replacement
        }.asKcmlIrType(builtIns)
    }

    override fun equals(other: Any?): Boolean = other is K2IrType && delegate == other.delegate
    override fun hashCode(): Int = delegate.hashCode()
}