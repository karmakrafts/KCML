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

import dev.karmakrafts.kcml.api.ir.element.IrFunction
import dev.karmakrafts.kcml.api.ir.element.IrType
import dev.karmakrafts.kcml.api.ir.element.IrTypeArgument

/**
 * Returns the `FunctionN` type for the regular parameters and return type of this function.
 * Receivers and context parameters are excluded. Uses the [factory]'s built-ins lookup scope.
 */
public fun IrFunction.getFunctionType(factory: IrFactory = IrApi.factory): IrType =
    functionType(factory.builtInsFinder, "kotlin", "Function")

/**
 * Returns the reflective `KFunctionN` type for the regular parameters and return type of this function.
 * Receivers and context parameters are excluded. Uses the [factory]'s built-ins lookup scope.
 */
public fun IrFunction.getKFunctionType(factory: IrFactory = IrApi.factory): IrType =
    functionType(factory.builtInsFinder, "kotlin.reflect", "KFunction")

private fun IrFunction.functionType(finder: IrDeclarationFinder, packageName: String, prefix: String): IrType {
    val parameterTypes = parameters.filter { it.kind == IrParameterKind.REGULAR }.map { it.type }
    val name = "$prefix${parameterTypes.size}"
    val functionClass = checkNotNull(finder.findClass(packageName, name)?.owner) {
        "Could not resolve function class $packageName.$name"
    }
    return functionClass.defaultType.withTypeArguments((parameterTypes + returnType).map { IrTypeArgument.Projection(it) })
}