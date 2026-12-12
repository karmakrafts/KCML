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

import dev.karmakrafts.kcml.api.ir.element.IrAnnotationContainer
import dev.karmakrafts.kcml.api.ir.element.IrCall
import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrMemberAccess

private fun IrAnnotationContainer.annotationsNamed(type: String): Sequence<IrCall> =
    annotations.asSequence().filter { it.type.classifier?.owner?.qualifiedName == type }

/** Gets all occurrences of the annotation with the fully qualified name [type], in provider order. */
public fun IrAnnotationContainer.getAnnotations(type: String): List<IrCall> = annotationsNamed(type).toList()

/** Gets the zero-based occurrence of an annotation with the fully qualified name [type]. */
public fun IrAnnotationContainer.getAnnotation(type: String, index: Int = 0): IrCall? =
    annotationsNamed(type).elementAtOrNull(index)

/** Checks whether this declaration or file carries the annotation with the fully qualified name [type]. */
public fun IrAnnotationContainer.hasAnnotation(type: String): Boolean = annotationsNamed(type).any()

/** Gets an annotation on the referenced declaration, or null when the target is unbound or unannotated. */
public fun IrMemberAccess.getTargetAnnotation(type: String, index: Int = 0): IrCall? =
    target.owner?.getAnnotation(type, index)

/** Checks whether the referenced declaration carries the annotation with the fully qualified name [type]. */
public fun IrMemberAccess.hasTargetAnnotation(type: String): Boolean = target.owner?.hasAnnotation(type) == true

/** Gets an explicitly supplied annotation argument by parameter name, without resolving default arguments. */
public fun IrAnnotationContainer.getRawAnnotationValue(type: String, name: String, index: Int = 0): IrExpression? {
    val annotation = getAnnotation(type, index) ?: return null
    val constructor = annotation.target.owner ?: return null
    val parameterIndex = constructor.parameters.indexOfFirst { it.kind == IrParameterKind.REGULAR && it.name == name }
    return annotation.arguments.getOrNull(parameterIndex)
}

/** Gets a scalar argument of the requested Kotlin type. */
public inline fun <reified T : Any> IrAnnotationContainer.getAnnotationValue(
    type: String, name: String, index: Int = 0
): T? = getRawAnnotationValue(type, name, index).unwrapConstValue<T>()

/** Gets array argument values, preserving nulls for incompatible elements. */
public inline fun <reified T : Any> IrAnnotationContainer.getAnnotationValues(
    type: String, name: String, index: Int = 0
): List<T?> = getRawAnnotationValue(type, name, index).unwrapConstValues<T>()

/** Gets an enum argument by resolving the constant entry name against [T]. */
public inline fun <reified T : Enum<T>> IrAnnotationContainer.getEnumAnnotationValue(
    type: String, name: String, index: Int = 0
): T? = getRawAnnotationValue(type, name, index).unwrapEnumConstValue<T>()

/** Gets enum array argument values, preserving nulls for unknown entries. */
public inline fun <reified T : Enum<T>> IrAnnotationContainer.getEnumAnnotationValues(
    type: String, name: String, index: Int = 0
): List<T?> = getRawAnnotationValue(type, name, index).unwrapEnumConstValues<T>()