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

import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.builders.declarations.buildFun
import org.jetbrains.kotlin.ir.declarations.impl.IrExternalPackageFragmentImpl
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.symbols.impl.IrExternalPackageFragmentSymbolImpl
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class K2IrDeclarationContainerTest {
    @OptIn(UnsafeDuringIrConstructionAPI::class)
    @Test
    fun exposesCurrentDeclarationsInExternalPackageFragmentOrder() = withIr("fun anchor() = Unit") {
        val fragment = IrExternalPackageFragmentImpl(IrExternalPackageFragmentSymbolImpl(), FqName("external"), module)
        val wrapped = fragment.wrap<K2IrDeclarationContainer<*>>()
        assertTrue(wrapped.declarations.isEmpty())

        val members = listOf("second", "first").map { memberName ->
            context.irFactory.buildFun {
                name = Name.identifier(memberName)
                returnType = builtIns.unitType
                visibility = DescriptorVisibilities.PUBLIC
            }.also { it.parent = fragment }
        }
        fragment.declarations.addAll(members)

        val declarations = wrapped.declarations
        assertEquals(listOf("second", "first"), declarations.map { it.name })
        assertEquals(members, declarations.map { it.asK2IrElement() })
        assertEquals(members.map { it.wrap<K2IrFunction<*>>() }, declarations)
    }
}