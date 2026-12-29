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
import consulo.markdown.localize.MarkdownLocalize;
import org.intellij.markdown.MarkdownLanguage;
import org.intellij.plugins.markdown.lang.MarkdownFileType;
import org.intellij.plugins.markdown.lang.formatter.MarkdownSampleProcessor;

/**
 * @author VISTALL
 * @since 2026-12-28
 */
@ExtensionImpl
public final class MarkdownCodeStyleProvider implements LanguageCodeStyleProvider {
    private static final int SAMPLE_RIGHT_MARGIN = 50;

    @Override
    public Language getLanguage() {
        return MarkdownLanguage.INSTANCE;
    }

    @Override
    public void describe(CodeStyleDescription description) {
        description.group(MarkdownCodeStyle.GROUP);
        description.completeSample(MarkdownSampleProcessor::process);

        description.indents(StandardIndents.BASIC).add(MarkdownCodeStyle.USE_FIXED_INDENTS_FOR_SUBLISTS);
        description.page(StandardCodeStylePages.INDENTS)
            .sample(MarkdownLocalize.codestyleIndents(), MarkdownFileType.INSTANCE);

        description.page(StandardCodeStylePages.SPACES)
            .add(
                MarkdownCodeStyle.FORCE_ONE_SPACE_BETWEEN_WORDS,
                MarkdownCodeStyle.FORCE_ONE_SPACE_AFTER_HEADER_SYMBOL,
                MarkdownCodeStyle.FORCE_ONE_SPACE_AFTER_LIST_BULLET,
                MarkdownCodeStyle.FORCE_ONE_SPACE_AFTER_BLOCKQUOTE_SYMBOL
            )
            .sample(MarkdownLocalize.codestyleSpaces(), MarkdownFileType.INSTANCE);

        description.page(StandardCodeStylePages.BLANK_LINES)
            .add(
                MarkdownCodeStyle.MAX_LINES_AROUND_HEADER,
                MarkdownCodeStyle.MAX_LINES_AROUND_BLOCK_ELEMENTS,
                MarkdownCodeStyle.MAX_LINES_BETWEEN_PARAGRAPHS,
                MarkdownCodeStyle.MIN_LINES_AROUND_HEADER,
                MarkdownCodeStyle.MIN_LINES_AROUND_BLOCK_ELEMENTS,
                MarkdownCodeStyle.MIN_LINES_BETWEEN_PARAGRAPHS
            )
            .sample(MarkdownLocalize.codestyleBlanklines(), MarkdownFileType.INSTANCE);

        description.page(StandardCodeStylePages.WRAPPING)
            .add(
                StandardCodeStyle.RIGHT_MARGIN,
                StandardCodeStyle.WRAP_ON_TYPING,
                MarkdownCodeStyle.WRAP_TEXT_IF_LONG,
                MarkdownCodeStyle.WRAP_TEXT_INSIDE_BLOCKQUOTES,
                MarkdownCodeStyle.KEEP_LINE_BREAKS_INSIDE_TEXT_BLOCKS,
                MarkdownCodeStyle.INSERT_QUOTE_ARROWS_ON_WRAP,
                MarkdownCodeStyle.FORMAT_TABLES,
                MarkdownCodeStyle.TABLE_STYLE,
                MarkdownCodeStyle.UNORDERED_LIST_MARKER,
                MarkdownCodeStyle.ORDERED_LIST_MARKER
            )
            .sample(MarkdownLocalize.codestyleWrapping(), MarkdownFileType.INSTANCE)
            .sampleRightMargin(SAMPLE_RIGHT_MARGIN);
    }
}
