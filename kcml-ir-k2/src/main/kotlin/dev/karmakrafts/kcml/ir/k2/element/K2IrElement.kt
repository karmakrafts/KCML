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

import org.jetbrains.kotlin.ir.IrBuiltIns
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.declarations.IrAnnotationContainer
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrDeclarationContainer
import org.jetbrains.kotlin.ir.declarations.IrDeclarationParent
import org.jetbrains.kotlin.ir.declarations.IrDeclarationWithName
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrBody
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrExpressionBody
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.util.fqNameWhenAvailable
import org.jetbrains.kotlin.ir.util.patchDeclarationParents
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import dev.karmakrafts.kcml.api.ir.IrParameterKind as KcmlIrParameterKind
import dev.karmakrafts.kcml.api.ir.element.IrBody as KcmlIrBody
import dev.karmakrafts.kcml.api.ir.element.IrCall as KcmlIrCall
import dev.karmakrafts.kcml.api.ir.element.IrDeclaration as KcmlIrDeclaration
import dev.karmakrafts.kcml.api.ir.element.IrElement as KcmlIrElement
import dev.karmakrafts.kcml.api.ir.element.IrExpression as KcmlIrExpression

/** Wraps a compiler IR node without copying it. Wrappers compare equal by node identity. */
fun IrElement.asKcmlIrElement(builtIns: IrBuiltIns): KcmlIrElement = wrapK2IrElement(builtIns)

/** Returns the underlying compiler IR node; rejects elements from other providers. */
fun KcmlIrElement.asK2IrElement(): IrElement {
    require(this is K2IrElement<*>) { "Expected an element backed by K2 IR" }
    return delegate
}

internal inline fun <reified T : IrElement> KcmlIrElement.requireK2IrElement(): T =
    requireNotNull(asK2IrElement() as? T) { "Expected K2 IR ${T::class.simpleName}" }

internal fun IrDeclaration.asKcmlIrDeclaration(builtIns: IrBuiltIns): KcmlIrDeclaration =
    asKcmlIrElement(builtIns) as KcmlIrDeclaration

internal fun IrExpression.asKcmlIrExpression(builtIns: IrBuiltIns): KcmlIrExpression =
    asKcmlIrElement(builtIns) as KcmlIrExpression

internal fun IrBody.asKcmlIrBody(builtIns: IrBuiltIns): KcmlIrBody = asKcmlIrElement(builtIns) as KcmlIrBody

internal fun IrAnnotationContainer.asKcmlIrAnnotations(builtIns: IrBuiltIns): List<KcmlIrCall> =
    annotations.map { K2IrCall(it, builtIns) }

internal fun IrDeclaration.qualifiedNameOrNull(): String? =
    (this as? IrDeclarationWithName)?.fqNameWhenAvailable?.asString()

@OptIn(UnsafeDuringIrConstructionAPI::class)
internal fun IrDeclarationContainer.asKcmlIrDeclarations(builtIns: IrBuiltIns): List<KcmlIrDeclaration> =
    declarations.map { it.asKcmlIrDeclaration(builtIns) }

internal fun IrDeclaration.readParentOrNull(): IrDeclarationParent? = try {
    parent
} catch (_: IllegalStateException) {
    null
}

internal fun KcmlIrExpression.asK2IrExpressionBody(owner: IrDeclaration): IrExpressionBody {
    val expression = requireK2IrElement<IrExpression>()
    val body = owner.factory.createExpressionBody(expression.startOffset, expression.endOffset, expression)
    return body.patchDeclarationParents(owner.readParentOrNull())
}

internal fun IrValueParameter.asKcmlIrParameterKind(): KcmlIrParameterKind = when (kind) {
    IrParameterKind.DispatchReceiver -> KcmlIrParameterKind.DISPATCH_RECEIVER
    IrParameterKind.Context -> KcmlIrParameterKind.CONTEXT
    IrParameterKind.ExtensionReceiver -> KcmlIrParameterKind.EXTENSION_RECEIVER
    IrParameterKind.Regular -> KcmlIrParameterKind.REGULAR
}

internal open class K2IrElement<T : IrElement>(
    internal val delegate: T, protected val builtIns: IrBuiltIns
) : KcmlIrElement {
    override val startOffset: Int? get() = delegate.startOffset.takeIf { it >= 0 }
    override val endOffset: Int? get() = delegate.endOffset.takeIf { it >= 0 }
    override val children: List<KcmlIrElement>
        get() = buildList {
            delegate.acceptChildrenVoid(object : IrVisitorVoid() {
                override fun visitElement(element: IrElement) {
                    add(element.asKcmlIrElement(builtIns))
                }
            })
        }

    final override fun equals(other: Any?): Boolean = other is K2IrElement<*> && delegate === other.delegate
    final override fun hashCode(): Int = System.identityHashCode(delegate)
}