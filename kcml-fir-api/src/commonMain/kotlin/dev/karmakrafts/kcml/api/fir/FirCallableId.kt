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

package dev.karmakrafts.kcml.api.fir

/**
 * Identifies a top-level callable or member of a non-local class. Overloads share the same ID.
 * Local callables and members of local classes are outside the scope of callable generation callbacks.
 *
 * @property packageName Dot-separated package name, or the empty string for the root package.
 * @property callableName Simple name of the callable, or [FirCallableId.CONSTRUCTOR_NAME] for a constructor.
 * @property relativeClassName Dot-separated owner name such as `Outer.Inner`, or `null` for top-level callables.
 */
public data class FirCallableId( // @formatter:off
    public val packageName: String,
    public val callableName: String,
    public val relativeClassName: String? = null
) { // @formatter:on
    /** Special names used during callable discovery. */
    public companion object {
        /** Report this name during callable discovery to request constructor generation. */
        public const val CONSTRUCTOR_NAME: String = "<init>"
    }
}