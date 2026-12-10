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

package dev.karmakrafts.kcml.api.psi

/**
 * A half-open range measured in UTF-16 code units.
 *
 * @property startOffset The non-negative, inclusive start offset.
 * @property endOffset The exclusive end offset, at or after [startOffset].
 * @throws IllegalArgumentException if [startOffset] is negative or [endOffset] precedes it.
 */
public data class PsiTextRange(public val startOffset: Int, public val endOffset: Int) {
    init {
        require(startOffset >= 0 && endOffset >= startOffset) { "Invalid PSI text range: [$startOffset, $endOffset)" }
    }

    /** The number of UTF-16 code units in this range. */
    public val length: Int get() = endOffset - startOffset

    /** Returns whether [offset] is in this range, excluding [endOffset]. */
    public operator fun contains(offset: Int): Boolean = offset >= startOffset && offset < endOffset
}