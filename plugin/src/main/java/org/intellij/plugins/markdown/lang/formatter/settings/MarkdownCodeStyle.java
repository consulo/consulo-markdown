/*
 * Copyright 2000-2026 JetBrains s.r.o. and contributors.
 * Copyright 2013-2026 consulo.io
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
package org.intellij.plugins.markdown.lang.formatter.settings;

import consulo.language.codeStyle.localize.CodeStyleLocalize;
import consulo.language.codeStyle.property.CodeStyleProperty;
import consulo.language.codeStyle.property.CodeStylePropertyGroup;
import consulo.markdown.localize.MarkdownLocalize;

/**
 * The options of Markdown which the other languages do not have, read by the formatters of its dialects (MDX).
 */
public final class MarkdownCodeStyle {
    public static final CodeStylePropertyGroup GROUP = CodeStylePropertyGroup.create("Markdown");

    public static final CodeStyleProperty<Boolean> FORCE_ONE_SPACE_BETWEEN_WORDS = GROUP.bool("FORCE_ONE_SPACE_BETWEEN_WORDS")
        .title(MarkdownLocalize.codeStyleForceOneSpaceBetweenWords())
        .section(MarkdownLocalize.codeStyleForceOneSpaceSection())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> WRAP_TEXT_IF_LONG = GROUP.bool("WRAP_TEXT_IF_LONG")
        .title(MarkdownLocalize.codeStyleWrapTextIfLong())
        .section(CodeStyleLocalize.sectionGeneral())
        .defaultValue(true)
        .build();

    private MarkdownCodeStyle() {
    }
}
