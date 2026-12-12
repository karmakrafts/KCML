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

import dev.karmakrafts.kcml.api.fir.FirCallableId
import dev.karmakrafts.kcml.api.fir.FirClassId
import dev.karmakrafts.kcml.fir.k2.symbol.asK2FirSymbol
import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.FirSourceModuleData
import org.jetbrains.kotlin.fir.PrivateSessionConstructor
import org.jetbrains.kotlin.fir.declarations.builder.buildRegularClass
import org.jetbrains.kotlin.fir.declarations.impl.FirDeclarationStatusImpl
import org.jetbrains.kotlin.fir.declarations.origin
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.resolve.ScopeSession
import org.jetbrains.kotlin.fir.scopes.DelicateScopeAPI
import org.jetbrains.kotlin.fir.scopes.FirKotlinScopeProvider
import org.jetbrains.kotlin.fir.scopes.impl.FirClassDeclaredMemberScope
import org.jetbrains.kotlin.fir.scopes.impl.FirNestedClassifierScope
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames
import org.jetbrains.kotlin.platform.jvm.JvmPlatforms
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

class K2FirGenerationInputsTest {
    private object TestKey : GeneratedDeclarationKey()

    @Test
    fun preservesClassIdPackageNestingAndLocality() {
        val root = ClassId.topLevel(FqName("Top"))
        val nested = ClassId(FqName("some.pkg"), FqName("Outer.Inner"), false)
        val local = ClassId(FqName("some.pkg"), FqName("Outer.Inner"), true)
        assertEquals(FirClassId("", "Top"), root.asKcmlFirClassId())
        assertEquals(FirClassId("some.pkg", "Outer.Inner"), nested.asKcmlFirClassId())
        assertEquals(FirClassId("some.pkg", "Outer.Inner", isLocal = true), local.asKcmlFirClassId())
        for (id in listOf(root, nested, local)) {
            assertEquals(id, id.asKcmlFirClassId().asK2ClassId())
        }
    }

    @Test
    fun preservesCallableIdsAndConstructorDiscoveryName() {
        val name = Name.identifier("when")
        val owner = ClassId(FqName("some.pkg"), FqName("Outer.Inner"), false)
        val topLevel = CallableId(FqName.ROOT, name)
        val member = CallableId(owner, name)
        assertEquals(FirCallableId("", "when"), topLevel.asKcmlFirCallableId())
        assertEquals(FirCallableId("some.pkg", "when", "Outer.Inner"), member.asKcmlFirCallableId())
        for (id in listOf(topLevel, member, CallableId(owner, SpecialNames.INIT))) {
            assertEquals(id, id.asKcmlFirCallableId().asK2CallableId())
            assertEquals(id.asKcmlFirCallableId(), id.asKcmlFirCallableIdOrNull())
        }
        assertEquals(SpecialNames.INIT, FirCallableId.CONSTRUCTOR_NAME.asK2FirName())
    }

    @Test
    fun rejectsLocalCallableIdsRatherThanDroppingLocality() {
        val name = Name.identifier("local")
        val localOwner = ClassId(FqName("sample"), FqName("Local"), true)
        assertFailsWith<IllegalArgumentException> { CallableId(name).asKcmlFirCallableId() }
        assertFailsWith<IllegalArgumentException> { CallableId(localOwner, name).asKcmlFirCallableId() }
        assertNull(CallableId(name).asKcmlFirCallableIdOrNull())
        assertNull(CallableId(localOwner, name).asKcmlFirCallableIdOrNull())
        assertFailsWith<IllegalArgumentException> {
            FirCallableId(CallableId.PACKAGE_FQ_NAME_FOR_LOCAL.asString(), "local").asK2CallableId()
        }
    }

    @Test
    fun missingScopesDoNotRequireABoundOwner() {
        val owner = FirRegularClassSymbol(ClassId.topLevel(FqName("sample.Owner")))
        val members = MemberGenerationContext(owner, null).asKcmlFirMemberGenerationContext()
        val nested = NestedClassGenerationContext(owner, null).asKcmlFirNestedClassGenerationContext()
        assertSame(owner, members.owner.asK2FirSymbol())
        assertSame(owner, nested.owner.asK2FirSymbol())
        assertEquals(FirClassId("sample", "Owner"), members.ownerId)
        assertEquals(members.ownerId, nested.ownerId)
        assertNull(members.declaredCallableNames)
        assertNull(nested.declaredClassifierNames)
    }

    @OptIn(PrivateSessionConstructor::class, DelicateScopeAPI::class)
    @Test
    fun snapshotsOnlyNamesFromSuppliedDeclaredScopes() {
        val owner = FirRegularClassSymbol(ClassId.topLevel(FqName("sample.Owner")))
        val session = object : FirSession(Kind.Source) {}
        val klass = buildRegularClass {
            moduleData = FirSourceModuleData(
                Name.identifier("test"), emptyList(), emptyList(), emptyList(), JvmPlatforms.defaultJvmPlatform
            )
            origin = TestKey.origin
            status = FirDeclarationStatusImpl(Visibilities.Public, Modality.FINAL)
            scopeProvider = FirKotlinScopeProvider()
            classKind = ClassKind.CLASS
            name = owner.classId.shortClassName
            symbol = owner
        }
        val callableNames = mutableSetOf(SpecialNames.INIT, Name.identifier("read"))
        val classifierNames = mutableSetOf(Name.identifier("Nested"), Name.identifier("Alias"))
        val members = object : FirClassDeclaredMemberScope(owner.classId) {
            override fun getCallableNames(): Set<Name> = callableNames
            override fun getClassifierNames(): Set<Name> = error("Not a member-generation input")
            override fun withReplacedSessionOrNull(newSession: FirSession, newScopeSession: ScopeSession) = null
        }
        val nested = object : FirNestedClassifierScope(klass, session) {
            override fun getClassifierNames(): Set<Name> = classifierNames
            override fun getNestedClassSymbol(name: Name) = error("Unexpected classifier lookup: $name")
            override fun isEmpty(): Boolean = classifierNames.isEmpty()
            override fun withReplacedSessionOrNull(newSession: FirSession, newScopeSession: ScopeSession) = null
        }

        val memberInput = MemberGenerationContext(owner, members).asKcmlFirMemberGenerationContext()
        val nestedInput = NestedClassGenerationContext(owner, nested).asKcmlFirNestedClassGenerationContext()
        callableNames.clear()
        classifierNames.clear()
        assertEquals(setOf(FirCallableId.CONSTRUCTOR_NAME, "read"), memberInput.declaredCallableNames)
        assertEquals(setOf("Nested", "Alias"), nestedInput.declaredClassifierNames)
        assertEquals(
            emptySet(), MemberGenerationContext(owner, members).asKcmlFirMemberGenerationContext().declaredCallableNames
        )
        assertEquals(
            emptySet(),
            NestedClassGenerationContext(owner, nested).asKcmlFirNestedClassGenerationContext().declaredClassifierNames
        )
    }
}