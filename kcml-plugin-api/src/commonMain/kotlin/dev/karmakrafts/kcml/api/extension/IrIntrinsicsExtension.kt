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

package dev.karmakrafts.kcml.api.extension

import dev.karmakrafts.kcml.api.backend.IrBackend
import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.api.ir.element.IrCall
import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrModule

/**
 * Contributes custom intrinsic handling during Kotlin IR processing.
 *
 * KCML visits every call in a module and delegates recognized calls to this extension, allowing it
 * to replace the call with a custom IR expression before backend code generation.
 */
public interface IrIntrinsicsExtension : IrExtension {
    /**
     * Determines whether an IR call should be processed as an intrinsic by this extension.
     *
     * @param call IR call being considered during module processing.
     * @param backend KCML context exposing the active target backend.
     * @return `true` when [process] should replace [call].
     */
    public fun shouldProcess(call: IrCall, backend: IrBackend): Boolean

    /**
     * Replaces a recognized IR call with a custom expression.
     *
     * @param call IR call selected by [shouldProcess].
     * @param backend KCML context exposing the active target backend.
     * @return expression that replaces [call] in the processed module.
     */
    public fun process(call: IrCall, backend: IrBackend): IrExpression

    /**
     * Visits module calls, processing their children before replacing calls selected by [shouldProcess].
     *
     * @param module Kotlin IR module to transform in place.
     * @param backend KCML context exposing the active target backend.
     */
    override fun process(module: IrModule, backend: IrBackend) {
        IrApi.factory.transformExpressions(module) { expression ->
            if (expression is IrCall && !expression.isConstructorCall && shouldProcess(expression, backend)) {
                backend.logger.info("Processing IR intrinsic call ${expression.target.owner?.name ?: expression.target}")
                process(expression, backend)
            }
            else expression
        }
    }
}