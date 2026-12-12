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

package dev.karmakrafts.kcml.fir.k2

import dev.karmakrafts.kcml.api.fir.FirCallableId
import dev.karmakrafts.kcml.api.fir.FirClassId
import dev.karmakrafts.kcml.api.fir.FirMemberGenerationContext
import dev.karmakrafts.kcml.api.fir.FirNestedClassGenerationContext
import dev.karmakrafts.kcml.fir.k2.symbol.asKcmlFirSymbol
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.ClassIdBasedLocality
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

/** Copies the identifier and its raw locality flag without resolving the class. */
@OptIn(ClassIdBasedLocality::class)
fun ClassId.asKcmlFirClassId(): FirClassId = FirClassId(packageFqName.asString(), relativeClassName.asString(), isLocal)

/** Recreates a compiler class identifier without resolving the class. */
fun FirClassId.asK2ClassId(): ClassId = ClassId(FqName(packageName), FqName(relativeClassName), isLocal)

/** Copies a non-local callable identifier. */
fun CallableId.asKcmlFirCallableId(): FirCallableId {
    return requireNotNull(asKcmlFirCallableIdOrNull()) { "Local callable IDs are not supported by FirCallableId" }
}

/** Copies a compiler callable identifier, or returns `null` if it is outside KCML's non-local generation scope. */
@OptIn(ClassIdBasedLocality::class)
fun CallableId.asKcmlFirCallableIdOrNull(): FirCallableId? =
    if (isLocal) null else FirCallableId(packageName.asString(), callableName.asString(), className?.asString())

/** Recreates a non-local compiler callable identifier. */
fun FirCallableId.asK2CallableId(): CallableId {
    val packageFqName = FqName(packageName)
    require(packageFqName != CallableId.PACKAGE_FQ_NAME_FOR_LOCAL) { "Local callable IDs are not supported by FirCallableId" }
    return CallableId(packageFqName, relativeClassName?.let(::FqName), callableName.asK2FirName())
}

/** Converts a callback name, including special names such as [FirCallableId.CONSTRUCTOR_NAME]. */
fun String.asK2FirName(): Name = Name.guessByFirstCharacter(this)

/** Snapshots the context without looking up a missing scope or resolving any symbols. */
fun MemberGenerationContext.asKcmlFirMemberGenerationContext(): FirMemberGenerationContext = FirMemberGenerationContext(
    owner.asKcmlFirSymbol(),
    owner.classId.asKcmlFirClassId(),
    declaredScope?.getCallableNames()?.mapTo(mutableSetOf(), Name::asString)
)

/** Snapshots the context without looking up a missing scope or resolving any symbols. */
fun NestedClassGenerationContext.asKcmlFirNestedClassGenerationContext(): FirNestedClassGenerationContext =
    FirNestedClassGenerationContext(
        owner.asKcmlFirSymbol(),
        owner.classId.asKcmlFirClassId(),
        declaredScope?.getClassifierNames()?.mapTo(mutableSetOf(), Name::asString)
    )