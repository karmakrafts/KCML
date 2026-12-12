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

import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrField
import dev.karmakrafts.kcml.api.ir.symbol.IrFieldSymbol

/** Reads this field. Supply [receiver] for an instance field and omit it for a static field. */
public fun IrField.load(receiver: IrExpression? = null, factory: IrFactory = IrApi.factory): IrExpression =
    factory.createGetField(this, receiver)

/** Reads the field identified by this bound field symbol. */
public fun IrFieldSymbol.load(receiver: IrExpression? = null, factory: IrFactory = IrApi.factory): IrExpression =
    checkNotNull(owner) { "Expected a bound IR field symbol" }.load(receiver, factory)

/** Assigns [value] to this field. Supply [receiver] for an instance field and omit it for a static field. */
public fun IrField.store(
    value: IrExpression, receiver: IrExpression? = null, factory: IrFactory = IrApi.factory
): IrExpression = factory.createSetField(this, value, receiver)

/** Assigns [value] to the field identified by this bound field symbol. */
public fun IrFieldSymbol.store(
    value: IrExpression, receiver: IrExpression? = null, factory: IrFactory = IrApi.factory
): IrExpression = checkNotNull(owner) { "Expected a bound IR field symbol" }.store(value, receiver, factory)