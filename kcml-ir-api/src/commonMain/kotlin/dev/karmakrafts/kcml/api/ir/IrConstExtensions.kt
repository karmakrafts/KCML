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

package dev.karmakrafts.kcml.api.ir

import dev.karmakrafts.kcml.api.ir.element.IrCall
import dev.karmakrafts.kcml.api.ir.element.IrClassReference
import dev.karmakrafts.kcml.api.ir.element.IrConstant
import dev.karmakrafts.kcml.api.ir.element.IrConstantArray
import dev.karmakrafts.kcml.api.ir.element.IrConstantPrimitive
import dev.karmakrafts.kcml.api.ir.element.IrElement
import dev.karmakrafts.kcml.api.ir.element.IrErrorExpression
import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrExpressionBody
import dev.karmakrafts.kcml.api.ir.element.IrGetEnumValue
import dev.karmakrafts.kcml.api.ir.element.IrGetField
import dev.karmakrafts.kcml.api.ir.element.IrVararg

/**
 * Unwraps an IR constant, or returns null if it has no supported constant representation.
 * Enum entries become names, class literals become IR types, and arrays and varargs become lists.
 *
 * @throws IllegalStateException for error expressions or non-expression vararg elements.
 */
public fun IrElement?.unwrapRawConstValue(): Any? = when (this) {
    is IrErrorExpression -> error("Cannot unwrap an IR error expression: $description")
    is IrExpressionBody -> expression.unwrapRawConstValue()
    is IrGetField -> target.owner?.initializer.unwrapRawConstValue()
    is IrGetEnumValue -> target.owner?.name
    is IrClassReference -> classType
    is IrConstant -> value
    is IrConstantPrimitive -> constant.value
    is IrConstantArray -> elements.map { it.unwrapRawConstValue() }
    is IrVararg -> elements.map {
        check(it is IrExpression) { "Annotation vararg element must be an expression" }
        it.unwrapRawConstValue()
    }

    is IrCall -> {
        val parameters = target.owner?.parameters.orEmpty()
        val dispatch = arguments.getOrNull(parameters.indexOfFirst { it.kind == IrParameterKind.DISPATCH_RECEIVER })
        val extension = arguments.getOrNull(parameters.indexOfFirst { it.kind == IrParameterKind.EXTENSION_RECEIVER })
        // Some backends wrap literals in conversion calls.
        ((dispatch as? IrConstant) ?: (extension as? IrConstant))?.value
    }

    else -> null
}

/** Gets the constant value if it has the requested Kotlin type. */
public inline fun <reified T : Any> IrElement?.unwrapConstValue(): T? = unwrapRawConstValue() as? T

/** Gets array values, preserving nulls for elements that do not have the requested type. */
public inline fun <reified T : Any> IrElement?.unwrapConstValues(): List<T?> =
    (unwrapRawConstValue() as? List<*>)?.map { it as? T }.orEmpty()

/** Resolves a constant enum entry by name without platform reflection. */
public inline fun <reified T : Enum<T>> IrElement?.unwrapEnumConstValue(): T? {
    val name = unwrapConstValue<String>() ?: return null
    return enumValues<T>().firstOrNull { it.name == name }
}

/** Resolves constant enum entries by name, preserving nulls for unknown entries. */
public inline fun <reified T : Enum<T>> IrElement?.unwrapEnumConstValues(): List<T?> {
    val entries = enumValues<T>().associateBy { it.name }
    return unwrapConstValues<String>().map { it?.let(entries::get) }
}