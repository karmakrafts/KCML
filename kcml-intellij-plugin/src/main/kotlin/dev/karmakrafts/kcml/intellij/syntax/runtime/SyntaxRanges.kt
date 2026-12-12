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

package dev.karmakrafts.kcml.intellij.syntax.runtime

import com.intellij.openapi.util.TextRange
import dev.karmakrafts.kcml.api.psi.PsiTextRange

internal fun PsiTextRange.toIdeRange(): TextRange = TextRange(startOffset, endOffset)

internal fun TextRange.toPsiRange(): PsiTextRange = PsiTextRange(startOffset, endOffset)

internal fun PsiTextRange.intersects(range: TextRange): Boolean =
    toIdeRange().intersects(range)
