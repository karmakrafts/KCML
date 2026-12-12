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

package dev.karmakrafts.kcml.gradle.fir

// Siblings are tried in model order by the dispatcher for their parent.
internal val firWrappers: List<FirNode> = listOf(
    firRoot,
    firDeclaration,
    firClass,
    firFunction,
    firConstructor,
    firProperty,
    firTypeParameter,
    firTypeAlias,
    firValueParameter,
    firExpression,
    firAnnotation,
    firTypeRef,

    firType,
    firErrorType,
    firClassLikeType,
    firTypeParameterType,
    firFlexibleType,
    firDefinitelyNotNullType,
    firIntersectionType,
    firUnionType,
    firCapturedType,

    firSymbol,
    firClassifierSymbol,
    firClassLikeSymbol,
    firCallableSymbol,
    firClassSymbol,
    firTypeAliasSymbol,
    firTypeParameterSymbol,
    firFunctionSymbol,
    firConstructorSymbol,
    firPropertySymbol,
    firValueParameterSymbol,
)
