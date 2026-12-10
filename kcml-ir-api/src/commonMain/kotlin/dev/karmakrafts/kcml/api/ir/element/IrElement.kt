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

package dev.karmakrafts.kcml.api.ir.element

/**
 * Walks the receiver's descendants in depth-first pre-order, excluding the receiver itself.
 *
 * Children are read lazily through [IrElement.children]. Each child is yielded before its
 * descendants, and siblings are visited in the order given by their parent's child list.
 * Each iteration starts a new traversal; the sequence is not a snapshot of the tree.
 *
 * @return A sequence that is empty if the receiver has no children.
 */
public fun IrElement.descendants(): Sequence<IrElement> = sequence {
    val stack = ArrayDeque<Iterator<IrElement>>()
    stack.addLast(children.iterator())
    while (stack.isNotEmpty()) {
        val siblings = stack.last()
        if (!siblings.hasNext()) {
            stack.removeLast()
            continue
        }
        val child = siblings.next()
        yield(child)
        stack.addLast(child.children.iterator())
    }
}