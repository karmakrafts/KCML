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

import dev.karmakrafts.kcml.api.ir.symbol.IrClassSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrClassifierSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrConstructorSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrFunctionSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrPropertySymbol

/** Finds IR declarations in a provider's lookup scope. Use an empty string for the root package. */
public interface IrDeclarationFinder {
    /** Finds a class by its dot-separated name relative to [packageName], or returns null. */
    public fun findClass(packageName: String, relativeName: String): IrClassSymbol?

    /** Finds a class or type alias by its dot-separated name relative to [packageName], or returns null. */
    public fun findClassifier(packageName: String, relativeName: String): IrClassifierSymbol?

    /** Finds constructors of a class named relative to [packageName], or returns an empty list. */
    public fun findConstructors(packageName: String, relativeName: String): List<IrConstructorSymbol>

    /** Finds functions named [name]. Supply [className] relative to [packageName] for class members. */
    public fun findFunctions(packageName: String, name: String, className: String? = null): List<IrFunctionSymbol>

    /** Finds properties named [name]. Supply [className] relative to [packageName] for class members. */
    public fun findProperties(packageName: String, name: String, className: String? = null): List<IrPropertySymbol>
}