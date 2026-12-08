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

package dev.karmakrafts.kcml.api.extension.syntax

import dev.karmakrafts.kcml.api.ExperimentalKcmlApi
import org.jetbrains.kotlin.com.intellij.lang.PsiBuilder
import org.jetbrains.kotlin.com.intellij.psi.tree.IElementType

/**
 * Parses a custom prefix followed by an ordinary Kotlin construct as a single node.
 *
 * [parsePrefix] must consume the entire prefix and return `true`, or return `false` to decline.
 * Its tokens become a [prefixType] child of the node produced by [ParsingContext.parse],
 * rather than a sibling or a nested copy of that node. This is useful for custom modifier lists
 * or other prefixes of declarations, expressions and types. The Kotlin callback must produce
 * one complete node covering the suffix. All tokens, markers and diagnostics are rolled back
 * if either parser declines or throws. Token remappings follow [PsiBuilder]'s rollback contract.
 *
 * @param prefixType node type to wrap around the tokens consumed by [parsePrefix].
 * @param rule Kotlin grammar rule for the suffix, defaulting to this context's rule.
 * @param parsePrefix speculative prefix parser, with the current builder as its receiver.
 * @return whether the combined construct was parsed.
 * @throws IllegalStateException if a successful callback consumes no tokens or produces no suffix node.
 */
@ExperimentalKcmlApi
public fun ParsingContext.parseWithPrefix( // @formatter:off
    prefixType: IElementType,
    rule: GrammarRule = this.rule,
    parsePrefix: PsiBuilder.() -> Boolean
): Boolean { // @formatter:on
    val start = builder.currentOffset
    val combined = builder.mark()
    val prefix = builder.mark()
    var completed = false
    try {
        if (!builder.parsePrefix()) return false
        check(builder.currentOffset > start) { "A successful prefix parser must consume tokens" }
        prefix.done(prefixType)
        val suffixStart = builder.currentOffset
        if (!parse(rule)) return false
        val parsed = builder.latestDoneMarker
        check(builder.currentOffset > suffixStart && parsed != null && parsed.startOffset >= suffixStart) {
            "A successful Kotlin parser must produce a suffix node and consume tokens"
        }
        val type = parsed.tokenType
        check(parsed is PsiBuilder.Marker) { "The Kotlin suffix node must have a replaceable marker" }
        parsed.drop()
        combined.done(type)
        completed = true
        return true
    }
    finally {
        if (!completed) combined.rollbackTo()
    }
}