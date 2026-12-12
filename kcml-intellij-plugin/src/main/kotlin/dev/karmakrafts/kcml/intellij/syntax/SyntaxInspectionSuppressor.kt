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

package dev.karmakrafts.kcml.intellij.syntax

import com.intellij.codeInspection.InspectionSuppressor
import com.intellij.codeInspection.SuppressQuickFix
import com.intellij.psi.PsiElement
import dev.karmakrafts.kcml.api.ExperimentalKcmlApi
import dev.karmakrafts.kcml.intellij.syntax.runtime.SyntaxAnalysis
import dev.karmakrafts.kcml.intellij.syntax.runtime.intersects
import org.jetbrains.kotlin.psi.KtFile

@OptIn(ExperimentalKcmlApi::class)
internal class SyntaxInspectionSuppressor : InspectionSuppressor {
    // In IDE-land, we don't really care about compile targets
    @Suppress("KCML_TARGET_SPECIFIC_CODE")
    override fun isSuppressedFor(element: PsiElement, toolId: String): Boolean {
        val source = element.containingFile as? KtFile ?: return false
        (val inspectionToolIds, val inspectionRules, val desugared) = SyntaxAnalysis.result(source) ?: return false
        if (toolId !in inspectionToolIds) return false
        return desugared || inspectionRules.any { it.range.intersects(element.textRange) }
    }

    override fun getSuppressActions(element: PsiElement?, toolId: String): Array<SuppressQuickFix> = emptyArray()
}