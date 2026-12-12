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

package dev.karmakrafts.kcml.processor

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.irBlockBody
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.builders.irVararg
import org.jetbrains.kotlin.ir.declarations.IrDeclarationOrigin
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.defaultType
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.deepCopyWithSymbols
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid

internal class ExtensionMetadataBodies : IrGenerationExtension {
    @OptIn(UnsafeDuringIrConstructionAPI::class)
    override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
        val finder by lazy { pluginContext.finderForBuiltins() }
        val dependencyFactory by lazy { finder.findFunctions(KCMLNames.dependencyFactory).single() }
        val elementType by lazy { checkNotNull(finder.findClass(KCMLNames.dependencyType)).defaultType }
        val listOf by lazy {
            finder.findFunctions(KCMLNames.listOf)
                .single { it.owner.parameters.singleOrNull()?.varargElementType != null }
        }
        moduleFragment.acceptChildrenVoid(object : IrVisitorVoid() {
            override fun visitElement(element: IrElement) {
                element.acceptChildrenVoid(this)
            }

            override fun visitProperty(declaration: IrProperty) {
                if ((declaration.origin as? IrDeclarationOrigin.GeneratedByPlugin)?.pluginKey != ExtensionMetadataKey) {
                    super.visitProperty(declaration)
                    return
                }
                val getter = checkNotNull(declaration.getter)
                val annotations = declaration.parentAsClass.annotations
                val builder = DeclarationIrBuilder(pluginContext, getter.symbol)
                getter.body = builder.irBlockBody {
                    val value = if (declaration.name == KCMLNames.id) {
                        val marker = annotations.single { it.classSymbol.owner.classId == KCMLNames.extensionIdMarker }
                        checkNotNull(marker.argumentMapping[KCMLNames.id]).deepCopyWithSymbols()
                    }
                    else {
                        val dependencies = annotations.filter {
                            it.classSymbol.owner.classId == KCMLNames.extensionDependencyMarker
                        }.map { marker ->
                            irCall(dependencyFactory).apply {
                                KCMLNames.dependencyMarkerParameters.forEachIndexed { index, parameter ->
                                    arguments[index] = marker.argumentMapping[parameter]?.deepCopyWithSymbols()
                                }
                            }
                        }
                        irCall(listOf, getter.returnType).apply {
                            typeArguments[0] = elementType
                            arguments[0] = irVararg(elementType, dependencies)
                        }
                    }
                    +irReturn(value)
                }
            }
        })
    }
}