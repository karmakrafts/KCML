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

package dev.karmakrafts.kcml.api.plugin

/**
 * A plugin-local CLI option definition registered with [PreInitializationContext.addOption].
 *
 * @property optionName unprefixed, plugin-local option name.
 * @property valueDescription description of the expected value shown in compiler help.
 * @property description description of the option shown in compiler help.
 * @property required whether the compiler requires a value for this option.
 * @property allowMultipleOccurrences whether the option may be supplied more than once.
 */
public class CompilerOption(
    public val optionName: String,
    public val valueDescription: String,
    public val description: String,
    public val required: Boolean = true,
    public val allowMultipleOccurrences: Boolean = false
)