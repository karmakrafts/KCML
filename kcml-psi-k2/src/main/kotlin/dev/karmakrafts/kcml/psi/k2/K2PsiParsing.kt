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

package dev.karmakrafts.kcml.psi.k2

import dev.karmakrafts.kcml.api.psi.PsiBuilder
import dev.karmakrafts.kcml.api.psi.PsiLexer
import org.jetbrains.kotlin.com.intellij.lexer.Lexer
import org.jetbrains.kotlin.com.intellij.lang.PsiBuilder as IjPsiBuilder

/**
 * Adapts this K2 lexer to the common PSI API. Both views share the same lexer state.
 */
fun Lexer.asKcmlPsiLexer(): PsiLexer = K2PsiLexer(this)

/** Exposes a common lexer to K2. The lexer must return K2-backed token types. */
fun PsiLexer.asK2Lexer(): Lexer = if (this is K2PsiLexer) delegate else IjLexerAdapter(this)

/**
 * Adapts this K2 builder to the common PSI API. Both views share the same parser state.
 */
fun IjPsiBuilder.asKcmlPsiBuilder(): PsiBuilder = K2PsiBuilder(this)