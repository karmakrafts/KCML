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

package dev.karmakrafts.kcml.fir.k2

import org.jetbrains.kotlin.fir.FirModuleData
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.FirSourceModuleData
import org.jetbrains.kotlin.fir.PrivateSessionConstructor
import org.jetbrains.kotlin.fir.SessionConfiguration
import org.jetbrains.kotlin.fir.caches.FirCachesFactory
import org.jetbrains.kotlin.fir.caches.FirThreadUnsafeCachesFactory
import org.jetbrains.kotlin.fir.resolve.providers.FirSymbolProvider
import org.jetbrains.kotlin.fir.resolve.providers.impl.FirEmptySymbolProvider
import org.jetbrains.kotlin.fir.scopes.FirKotlinScopeProvider
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.platform.jvm.JvmPlatforms

@OptIn(PrivateSessionConstructor::class, SessionConfiguration::class)
internal fun createTestFirSession(): FirSession {
    val session = object : FirSession(Kind.Source) {}
    val module = FirSourceModuleData(
        Name.identifier("test"), emptyList(), emptyList(), emptyList(), JvmPlatforms.defaultJvmPlatform
    )
    module.bindSession(session)
    session.register(FirModuleData::class, module)
    session.register(FirCachesFactory::class, FirThreadUnsafeCachesFactory)
    session.register(FirKotlinScopeProvider::class, FirKotlinScopeProvider())
    session.register(FirSymbolProvider::class, FirEmptySymbolProvider(session))
    return session
}