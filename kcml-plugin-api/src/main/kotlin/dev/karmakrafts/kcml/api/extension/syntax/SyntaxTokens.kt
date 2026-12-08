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

import org.jetbrains.kotlin.lexer.KtKeywordToken
import org.jetbrains.kotlin.lexer.KtSingleValueToken
import org.jetbrains.kotlin.lexer.KtToken
import org.jetbrains.kotlin.lexer.KtTokens
import java.lang.reflect.Modifier
import java.util.concurrent.atomic.AtomicInteger

/**
 * Factory for token types introduced by syntax extensions, with automatically assigned unique IDs.
 *
 * Every token created here receives a unique [KtToken.tokenId] above all IDs declared
 * by the host's [KtTokens]. The allocator is shared by plugins through the host API classloader,
 * so tokens of different plugins never collide with each other or with
 * built-in tokens. Never pass `KtTokens.INVALID_Id` or other hard-coded IDs to Kotlin's own token
 * factories for extension tokens.
 *
 * Create each token once (for example in a companion object or a property) and compare it by
 * identity. Calls never intern: two calls with equal arguments return distinct tokens. IDs are
 * ephemeral and depend on creation order, so they must not be persisted. Thread-safe.
 */
public object SyntaxTokens {
    private val lastId: AtomicInteger = AtomicInteger(
        KtTokens::class.java.fields.asSequence()
        .filter { Modifier.isStatic(it.modifiers) && it.type == Int::class.javaPrimitiveType && it.name.endsWith("_Id") }
        .maxOf { it.getInt(null) })

    private fun allocateId(): Int = lastId.updateAndGet { current ->
        check(current < Int.MAX_VALUE) { "Syntax token ID space exhausted" }
        current + 1
    }

    @Suppress("NOTHING_TO_INLINE")
    private inline fun requireSpelling(value: String) {
        require(value.isNotEmpty() && value.none { it.isWhitespace() }) {
            "Token spelling must be non-empty and contain no whitespace"
        }
    }

    /** Creates a plain token with a unique ID. */
    public fun token(debugName: String): KtToken {
        require(debugName.isNotBlank()) { "Debug name must be specified for token" }
        return KtToken(debugName, allocateId())
    }

    /** Creates a token with a fixed [value] spelling and a unique ID. */
    public fun singleValue(debugName: String, value: String): KtSingleValueToken {
        require(debugName.isNotBlank()) { "Debug name must be specified for token" }
        requireSpelling(value)
        return KtSingleValueToken(debugName, value, allocateId())
    }

    /** Creates a hard keyword whose debug name equals [value]. */
    public fun keyword(value: String): KtKeywordToken = keyword(value, value)

    /** Creates a hard keyword spelled [value] with the given [debugName]. */
    public fun keyword(debugName: String, value: String): KtKeywordToken {
        require(debugName.isNotBlank()) { "Debug name must be specified for token" }
        requireSpelling(value)
        return KtKeywordToken.keyword(debugName, value, allocateId())
    }

    /** Creates a soft keyword spelled [value]. */
    public fun softKeyword(value: String): KtKeywordToken {
        requireSpelling(value)
        return KtKeywordToken.softKeyword(value, allocateId())
    }
}
