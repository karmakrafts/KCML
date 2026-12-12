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

internal val firClassLikeType: FirNode = semanticType(
    "FirClassLikeType", "ConeClassLikeType", "A type referring to a class or type alias.", FirProperty(
        "classId",
        FirNames.firClassId,
        "Identifier of the referenced classifier.",
        code("delegate.lookupTag.classId.%M()", FirNames.wrapClassId)
    )
)
