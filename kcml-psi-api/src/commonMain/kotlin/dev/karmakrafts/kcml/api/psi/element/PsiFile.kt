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

/** The root of a PSI tree for a source file, which may exist only in memory. */
public interface PsiFile : PsiElement {
    /** The file name, without its directory path. */
    public val name: String

    /** The original source of a derived file, or this file if it has no origin. */
    public val originalFile: PsiFile
}
