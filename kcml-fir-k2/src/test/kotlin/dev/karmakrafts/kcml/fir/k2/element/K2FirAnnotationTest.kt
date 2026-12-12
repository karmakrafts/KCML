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

import dev.karmakrafts.kcml.api.fir.FirClassId
import dev.karmakrafts.kcml.api.fir.element.FirAnnotation
import dev.karmakrafts.kcml.api.fir.element.FirTypeRef
import dev.karmakrafts.kcml.api.fir.getAnnotation
import dev.karmakrafts.kcml.api.fir.getAnnotations
import dev.karmakrafts.kcml.api.fir.hasAnnotation
import dev.karmakrafts.kcml.fir.k2.asK2ClassId
import org.jetbrains.kotlin.fir.expressions.builder.buildAnnotation
import org.jetbrains.kotlin.fir.expressions.builder.buildAnnotationArgumentMapping
import org.jetbrains.kotlin.fir.expressions.builder.buildArgumentList
import org.jetbrains.kotlin.fir.expressions.builder.buildBlock
import org.jetbrains.kotlin.fir.types.builder.buildResolvedTypeRef
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.impl.FirImplicitTypeRefImplWithoutSource
import org.jetbrains.kotlin.name.Name
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class K2FirAnnotationTest {
    @Test
    fun looksUpDirectAnnotationsInHostOrderAndExposesMappedArguments() {
        val id = FirClassId("sample", "Outer.Tag")
        val argument = buildBlock {}
        val first = buildAnnotation {
            annotationTypeRef = buildResolvedTypeRef { coneType = id.asK2ClassId().constructClassLikeType() }
            argumentMapping = buildAnnotationArgumentMapping { mapping[Name.identifier("message")] = argument }
        }
        val second = buildAnnotation {
            annotationTypeRef = buildResolvedTypeRef { coneType = id.asK2ClassId().constructClassLikeType() }
            argumentMapping = buildAnnotationArgumentMapping {}
        }
        val other = buildAnnotation {
            annotationTypeRef = buildResolvedTypeRef {
                coneType = FirClassId("", "Tag").asK2ClassId().constructClassLikeType()
            }
            argumentMapping = buildAnnotationArgumentMapping {}
        }
        val expression = buildBlock { annotations += listOf(first, other, second) }.asKcmlFirElement()

        assertEquals(expression.annotations, expression.children.filterIsInstance<FirAnnotation>())
        assertTrue(expression.hasAnnotation(id))
        assertTrue(expression.hasAnnotation("sample.Outer.Tag"))
        assertSame(first, expression.getAnnotation(id)?.asK2FirElement())
        assertSame(second, expression.getAnnotation("sample.Outer.Tag", 1)?.asK2FirElement())
        assertSame(other, expression.getAnnotation("Tag")?.asK2FirElement())
        assertEquals(listOf(expression.annotations[0], expression.annotations[2]), expression.getAnnotations(id))
        assertEquals(expression.getAnnotations(id), expression.getAnnotations("sample.Outer.Tag"))
        assertNull(expression.getAnnotation(id, -1))
        assertNull(expression.getAnnotation(id, 2))
        assertFalse(expression.hasAnnotation("other.Outer.Tag"))
        assertEquals(setOf("message"), expression.annotations[0].arguments.keys)
        assertSame(argument, expression.annotations[0].arguments.getValue("message").asK2FirElement())
        assertTrue(expression.annotations[2].arguments.isEmpty())
    }

    @Test
    fun keepsUnresolvedAnnotationsVisibleWithoutResolvingTheirTypes() {
        val annotation = buildAnnotation {
            annotationTypeRef = FirImplicitTypeRefImplWithoutSource
            argumentMapping = buildAnnotationArgumentMapping {}
        }
        val expression = buildBlock { annotations += annotation }
        val typeRef = buildResolvedTypeRef {
            coneType = FirClassId("sample", "Tag").asK2ClassId().constructClassLikeType()
            annotations += annotation
        }

        for (element in listOf(expression.asKcmlFirElement(), assertIs<FirTypeRef>(typeRef.asKcmlFirElement()))) {
            val wrapped = element.annotations.single()
            assertSame(annotation, wrapped.asK2FirElement())
            assertNull(wrapped.classId)
            assertFalse(element.hasAnnotation("sample.Tag"))
        }
        assertTrue(buildArgumentList {}.asKcmlFirElement().annotations.isEmpty())
    }
}