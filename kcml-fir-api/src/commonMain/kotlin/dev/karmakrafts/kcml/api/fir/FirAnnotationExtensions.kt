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

package dev.karmakrafts.kcml.api.fir

import dev.karmakrafts.kcml.api.fir.element.FirAnnotation
import dev.karmakrafts.kcml.api.fir.element.FirElement

/** Whether this node has a directly attached annotation with the known class ID [type]. */
public fun FirElement.hasAnnotation(type: FirClassId): Boolean = getAnnotation(type) != null

/** Whether this node has a directly attached annotation with the fully qualified class name [type]. */
public fun FirElement.hasAnnotation(type: String): Boolean = getAnnotation(type) != null

/** Gets the zero-based occurrence of [type] in host order, or `null` if absent. Unresolved types do not match. */
public fun FirElement.getAnnotation(type: FirClassId, index: Int = 0): FirAnnotation? =
    annotations.asSequence().filter { it.classId == type }.elementAtOrNull(index)

/** Gets the zero-based occurrence of the fully qualified name [type], or `null` if absent. */
public fun FirElement.getAnnotation(type: String, index: Int = 0): FirAnnotation? =
    annotations.asSequence().filter { it.classId.matchesQualifiedName(type) }.elementAtOrNull(index)

/** Gets all directly attached annotations with the known class ID [type], in host order. */
public fun FirElement.getAnnotations(type: FirClassId): List<FirAnnotation> = annotations.filter { it.classId == type }

/** Gets all directly attached annotations with the fully qualified name [type], in host order. */
public fun FirElement.getAnnotations(type: String): List<FirAnnotation> =
    annotations.filter { it.classId.matchesQualifiedName(type) }

private fun FirClassId?.matchesQualifiedName(name: String): Boolean = when {
    this == null || isLocal -> false
    packageName.isEmpty() -> name == relativeClassName
    else -> name == "$packageName.$relativeClassName"
}