/*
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

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.codeStyle.property.CodeStyleDescription;
import consulo.language.codeStyle.property.LanguageCodeStyleProvider;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.language.codeStyle.property.StandardCodeStylePages;
import consulo.language.codeStyle.property.StandardIndents;
import org.intellij.markdown.MarkdownLanguage;

/**
 * The pages have no sample, only the dialects have a formatter.
 *
 * @author VISTALL
 * @since 2026-12-28
 */
@ExtensionImpl
public final class MarkdownCodeStyleProvider implements LanguageCodeStyleProvider {
    @Override
    public Language getLanguage() {
        return MarkdownLanguage.INSTANCE;
    }

    @Override
    public void describe(CodeStyleDescription description) {
        description.group(MarkdownCodeStyle.GROUP);

        description.indents(StandardIndents.BASIC);

        description.page(StandardCodeStylePages.SPACES)
            .add(MarkdownCodeStyle.FORCE_ONE_SPACE_BETWEEN_WORDS);

        description.page(StandardCodeStylePages.WRAPPING)
            .add(
                StandardCodeStyle.RIGHT_MARGIN,
                StandardCodeStyle.WRAP_ON_TYPING,
                MarkdownCodeStyle.WRAP_TEXT_IF_LONG
            );
    }
}
