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

package dev.karmakrafts.kcml.gradle.ir

import com.squareup.kotlinpoet.INT
import dev.karmakrafts.kcml.gradle.ir.IrNames.api

internal val irElement: IrNode = IrNode(
    "IrElement",
    "IrElement",
    "An IR tree node. Offsets are null when there is no corresponding source location.",
    properties = listOf(
        IrProperty(
            "startOffset",
            INT.copy(nullable = true),
            doc = "The start offset of this node in the source, or null if unavailable."
        ), IrProperty(
            "endOffset",
            INT.copy(nullable = true),
            doc = "The end offset of this node in the source, or null if unavailable."
        ), IrProperty(
            "children",
            list(api("IrElement")),
            doc = "Immediate child nodes in traversal order, excluding the node itself."
        )
    )
)