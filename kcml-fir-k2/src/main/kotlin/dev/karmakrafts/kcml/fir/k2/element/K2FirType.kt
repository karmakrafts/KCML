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

package dev.karmakrafts.kcml.fir.k2.element

import dev.karmakrafts.kcml.api.fir.element.FirType
import dev.karmakrafts.kcml.api.fir.element.FirTypeProjection
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.types.ConeInferenceContext
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeConflictingProjection
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjection
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionIn
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionOut
import org.jetbrains.kotlin.fir.types.ConeRigidType
import org.jetbrains.kotlin.fir.types.ConeStarProjection
import org.jetbrains.kotlin.fir.types.ConeTypeProjection
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.withArguments
import org.jetbrains.kotlin.fir.types.withNullability
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.types.model.KotlinTypeMarker

/** Wraps a compiler FIR type without copying it. */
fun ConeKotlinType.asKcmlFirType(): FirType = wrapK2FirType()

/** Returns the underlying compiler FIR type; rejects types from other providers. */
fun FirType.asK2FirType(): ConeKotlinType {
    require(this is K2TypeDelegate<*>) { "Expected a type backed by K2 FIR" }
    return delegate
}

// Nullability rewrites only need structural equality to compare flexible bounds, not alias resolution.
private object StructuralTypeContext : ConeInferenceContext {
    override val session: FirSession get() = error("Structural FIR types do not have a session")
    override fun KotlinTypeMarker.asRigidType(): ConeRigidType? = this as? ConeRigidType
    override fun KotlinTypeMarker.isMarkedNullable(): Boolean = (this as ConeKotlinType).isMarkedNullable
}

internal fun ConeKotlinType.withKcmlNullability(nullable: Boolean): ConeKotlinType =
    withNullability(nullable, StructuralTypeContext)

internal fun ConeKotlinType.withKcmlTypeArguments(arguments: List<FirTypeProjection>): ConeKotlinType {
    require(arguments.size == typeArguments.size) { "The replacement must have the same number of type argument slots" }
    if (arguments.isEmpty()) return this
    return withArguments(arguments.map { it.asK2FirTypeProjection() }.toTypedArray())
}

internal fun ConeKotlinType.isKcmlArrayType(): Boolean =
    classId == StandardClassIds.Array || specializedArrayElementId() != null

internal fun ConeKotlinType.kcmlArrayElementType(): ConeKotlinType? {
    if (classId != StandardClassIds.Array) return specializedArrayElementId()?.constructClassLikeType()
    return when (val projection = typeArguments.singleOrNull()) {
        ConeStarProjection -> StandardClassIds.Any.constructClassLikeType(isMarkedNullable = true)
        is ConeKotlinTypeProjection -> projection.type
        null -> null
    }
}

private fun ConeKotlinType.specializedArrayElementId() = classId?.let {
    StandardClassIds.elementTypeByPrimitiveArrayType[it] ?: StandardClassIds.elementTypeByUnsignedArrayType[it]
}

internal fun ConeTypeProjection.asKcmlFirTypeProjection(): FirTypeProjection = when (this) {
    ConeStarProjection -> FirTypeProjection.Star
    is ConeKotlinType -> asKcmlFirType()
    is ConeKotlinTypeProjectionIn -> FirTypeProjection.In(type.asKcmlFirType())
    is ConeKotlinTypeProjectionOut -> FirTypeProjection.Out(type.asKcmlFirType())
    is ConeKotlinTypeConflictingProjection -> FirTypeProjection.Conflicting(type.asKcmlFirType())
}

internal fun FirTypeProjection.asK2FirTypeProjection(): ConeTypeProjection = when (this) {
    FirTypeProjection.Star -> ConeStarProjection
    is FirType -> asK2FirType()
    is FirTypeProjection.In -> ConeKotlinTypeProjectionIn(type.asK2FirType())
    is FirTypeProjection.Out -> ConeKotlinTypeProjectionOut(type.asK2FirType())
    is FirTypeProjection.Conflicting -> ConeKotlinTypeConflictingProjection(type.asK2FirType())
}
