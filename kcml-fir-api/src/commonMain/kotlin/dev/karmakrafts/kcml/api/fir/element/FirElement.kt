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

package dev.karmakrafts.kcml.api.fir.element

/** A read-only view of a FIR node at its current resolve phase. */
public interface FirElement {
    /** Inclusive source offset, or `null` if the node has no source. */
    public val sourceStartOffset: Int?

    /** Exclusive source offset, or `null` if the node has no source. */
    public val sourceEndOffset: Int?

    /** Direct children in host visitor order. Reading them does not advance resolution. */
    public val children: List<FirElement>
}