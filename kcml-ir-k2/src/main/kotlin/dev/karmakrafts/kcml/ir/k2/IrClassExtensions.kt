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

import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.IrBuiltIns
import org.jetbrains.kotlin.ir.builders.declarations.addConstructor
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrFactory
import org.jetbrains.kotlin.ir.expressions.impl.IrDelegatingConstructorCallImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrGetObjectValueImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrInstanceInitializerCallImpl
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.defaultType
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.util.SYNTHETIC_OFFSET
import org.jetbrains.kotlin.ir.util.constructors
import org.jetbrains.kotlin.ir.util.isObject
import org.jetbrains.kotlin.ir.util.superClass

/**
 * Adds a primary constructor suitable for a generated Kotlin object declaration.
 *
 * The constructor delegates to the class's direct superclass constructor and invokes the Kotlin IR
 * instance-initializer call required for initialized object instances.
 *
 * @param pluginContext IR plugin context used to create the constructor body and resolve built-ins.
 * @param startOffset source offset for the generated constructor, or [SYNTHETIC_OFFSET].
 * @param endOffset source offset for the generated constructor, or [SYNTHETIC_OFFSET].
 * @return the newly added primary constructor.
 */
fun IrClass.addDefaultObjectConstructor(
    pluginContext: IrPluginContext, startOffset: Int = SYNTHETIC_OFFSET, endOffset: Int = SYNTHETIC_OFFSET
): IrConstructor =
    addDefaultObjectConstructor(pluginContext.irBuiltIns, pluginContext.irFactory, startOffset, endOffset)

@OptIn(UnsafeDuringIrConstructionAPI::class)
internal fun IrClass.addDefaultObjectConstructor(
    builtIns: IrBuiltIns, factory: IrFactory, startOffset: Int = SYNTHETIC_OFFSET, endOffset: Int = SYNTHETIC_OFFSET
): IrConstructor {
    require(isObject && constructors.none()) { "Expected an IR object without a constructor" }
    val superclass = superClass ?: builtIns.anyClass.owner
    val constructor = requireNotNull(superclass.constructors.singleOrNull {
        it.parameters.isEmpty() && it.typeParameters.isEmpty() && !DescriptorVisibilities.isPrivate(it.visibility)
    }) { "Expected an accessible parameterless constructor on ${superclass.name}" }
    val superType = superTypes.firstOrNull { it.classOrNull == superclass.symbol } as? IrSimpleType
    val typeArguments = superType?.arguments.orEmpty().map {
        requireNotNull(it.typeOrNull) { "Expected concrete superclass type arguments" }
    }
    val delegation = IrDelegatingConstructorCallImpl(
        SYNTHETIC_OFFSET, SYNTHETIC_OFFSET, builtIns.unitType, constructor.symbol, typeArguments.size
    )
    typeArguments.forEachIndexed { index, type -> delegation.typeArguments[index] = type }
    return addConstructor {
        this.startOffset = startOffset
        this.endOffset = endOffset
        visibility = DescriptorVisibilities.PRIVATE
        isPrimary = true
    }.apply {
        body = factory.createBlockBody(SYNTHETIC_OFFSET, SYNTHETIC_OFFSET).apply {
            statements += delegation
            statements += IrInstanceInitializerCallImpl(
                SYNTHETIC_OFFSET, SYNTHETIC_OFFSET, this@addDefaultObjectConstructor.symbol, builtIns.unitType
            )
        }
    }
}

/**
 * Creates an IR expression that reads the singleton instance of this object class.
 *
 * @return a synthetic-offset object-value expression.
 */
fun IrClassSymbol.getObjectInstance(): IrGetObjectValueImpl = IrGetObjectValueImpl(
    startOffset = SYNTHETIC_OFFSET, endOffset = SYNTHETIC_OFFSET, type = defaultType, symbol = this@getObjectInstance
)