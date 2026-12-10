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

package dev.karmakrafts.kcml.api.psi.element

import dev.karmakrafts.kcml.api.psi.PsiTextRange

/** A PSI node implemented by a host. A node can become invalid after its tree changes. */
public interface PsiElement {
    /** Syntax type, or `null` for a synthetic element with no syntax node. */
    public val type: PsiElementType?

    /** The source text covered by this element. */
    public val text: String

    /** Range in the containing file or detached tree, or `null` if the element has no source range. */
    public val textRange: PsiTextRange?

    /** The immediate parent, or `null` if this element has no parent. */
    public val parent: PsiElement?

    /** The first direct child in source order, or `null` if there are no children. */
    public val firstChild: PsiElement?

    /** The last direct child in source order, or `null` if there are no children. */
    public val lastChild: PsiElement?

    /** The next element under the same parent, or `null` if there is none. */
    public val nextSibling: PsiElement?

    /** The preceding element under the same parent, or `null` if there is none. */
    public val previousSibling: PsiElement?

    /** The file containing this element, or `null` if it has no containing file. */
    public val containingFile: PsiFile?

    /** Whether the host still considers this element valid. */
    public val isValid: Boolean

    /** Whether the host permits edits to this element. */
    public val isWritable: Boolean

    /** The references reported by the host for this element. */
    public val references: List<PsiReference>

    /** Returns the deepest node at UTF-16 [offset] within [text], or `null` if none exists. */
    public fun findElementAt(offset: Int): PsiElement?

    /** Returns a copy without modifying the original tree. */
    public fun copy(): PsiElement

    /** Replaces this node with [replacement] and returns the inserted node. Requires host support for tree edits. */
    public fun replace(replacement: PsiElement): PsiElement

    /** Removes this node. Requires a host that supports tree edits. */
    public fun delete()
}

/** Returns the direct children in source order, including whitespace and comments. */
public fun PsiElement.children(): Sequence<PsiElement> = generateSequence(firstChild) { it.nextSibling }

/** Returns descendants in depth-first source order, excluding this node. Do not edit the tree while iterating. */
public fun PsiElement.descendants(): Sequence<PsiElement> = sequence {
    val pending = ArrayDeque<PsiElement>()
    firstChild?.let(pending::addLast)
    while (pending.isNotEmpty()) {
        val element = pending.removeLast()
        yield(element)
        element.nextSibling?.let(pending::addLast)
        element.firstChild?.let(pending::addLast)
    }
}
