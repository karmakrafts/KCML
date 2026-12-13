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

package dev.karmakrafts.kcml.gradle

import org.gradle.api.Action
import org.gradle.api.NamedDomainObjectContainer
import org.gradle.api.Project
import org.gradle.api.model.ObjectFactory
import javax.inject.Inject

open class KCMLDevExtension @Inject constructor( // @formatter:off
    @PublishedApi internal val project: Project,
    objects: ObjectFactory
) { // @formatter:on
    val plugins: NamedDomainObjectContainer<PluginDefinition> =
        objects.domainObjectContainer(PluginDefinition::class.java) { name ->
            PluginDefinition(name, project, objects)
        }

    fun plugins(action: Action<NamedDomainObjectContainer<PluginDefinition>>) {
        action.execute(plugins)
    }
}