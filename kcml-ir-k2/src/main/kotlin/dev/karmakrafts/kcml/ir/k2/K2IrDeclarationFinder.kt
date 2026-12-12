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

package dev.karmakrafts.kcml.ir.k2

import dev.karmakrafts.kcml.api.ir.IrDeclarationFinder
import dev.karmakrafts.kcml.api.ir.symbol.IrClassSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrClassifierSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrConstructorSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrFunctionSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrPropertySymbol
import dev.karmakrafts.kcml.ir.k2.symbol.asKcmlIrClassifierSymbol
import dev.karmakrafts.kcml.ir.k2.symbol.asKcmlIrSymbol
import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.ir.IrBuiltIns
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

/** Wraps a compiler declaration finder, retaining its lookup scope and source attribution. */
fun DeclarationFinder.asKcmlIrDeclarationFinder(builtIns: IrBuiltIns): IrDeclarationFinder =
    K2IrDeclarationFinder(this, builtIns)

private class K2IrDeclarationFinder(
    private val delegate: DeclarationFinder, private val builtIns: IrBuiltIns
) : IrDeclarationFinder {
    override fun findClass(packageName: String, relativeName: String): IrClassSymbol? =
        delegate.findClass(classId(packageName, relativeName))?.asKcmlIrSymbol(builtIns)

    override fun findClassifier(packageName: String, relativeName: String): IrClassifierSymbol? =
        delegate.findClassifier(classId(packageName, relativeName))?.asKcmlIrClassifierSymbol(builtIns)

    override fun findConstructors(packageName: String, relativeName: String): List<IrConstructorSymbol> =
        delegate.findConstructors(classId(packageName, relativeName)).map { it.asKcmlIrSymbol(builtIns) }

    override fun findFunctions(packageName: String, name: String, className: String?): List<IrFunctionSymbol> =
        delegate.findFunctions(callableId(packageName, name, className)).map { it.asKcmlIrSymbol(builtIns) }

    override fun findProperties(packageName: String, name: String, className: String?): List<IrPropertySymbol> =
        delegate.findProperties(callableId(packageName, name, className)).map { it.asKcmlIrSymbol(builtIns) }

    private fun classId(packageName: String, relativeName: String): ClassId =
        ClassId(qualifiedName(packageName, allowRoot = true), qualifiedName(relativeName), false)

    private fun callableId(packageName: String, name: String, className: String?): CallableId {
        val pkg = qualifiedName(packageName, allowRoot = true)
        val callableName = requireIdentifier(name)
        return if (className == null) CallableId(pkg, callableName)
        else CallableId(pkg, qualifiedName(className), callableName)
    }

    private fun qualifiedName(value: String, allowRoot: Boolean = false): FqName {
        if (allowRoot && value.isEmpty()) return FqName.ROOT
        value.split('.').forEach(::requireIdentifier)
        return FqName(value)
    }
}

internal fun requireIdentifier(value: String): Name {
    require(Name.isValidIdentifier(value)) { "Invalid IR identifier: $value" }
    return Name.identifier(value)
}