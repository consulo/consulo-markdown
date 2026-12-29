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
package org.intellij.plugins.markdown.lang.formatter;

import consulo.document.util.TextRange;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.util.lang.StringUtil;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownTextUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The parts of a file between the tags which turn the formatter off and on.
 * <p>
 * A comment of Markdown is a block of HTML without a node of its own, so the tags are looked up in the lines of the text. The line of a tag
 * which turns the formatter off belongs to the disabled part, the line of a tag which turns it on does not.
 */
final class MarkdownDisabledRanges {
    private final List<TextRange> myRanges;

    private MarkdownDisabledRanges(List<TextRange> ranges) {
        myRanges = ranges;
    }

    static MarkdownDisabledRanges of(CharSequence text, CodeStyleSettings settings) {
        List<TextRange> ranges = new ArrayList<>();
        if (settings.FORMATTER_TAGS_ENABLED) {
            int disabledFrom = -1;
            for (int lineStart = 0; lineStart < text.length(); ) {
                int lineEnd = MarkdownTextUtil.getLineEnd(text, lineStart);
                CharSequence line = text.subSequence(lineStart, lineEnd);
                if (disabledFrom < 0) {
                    if (findTag(line, settings) == Tag.OFF) {
                        disabledFrom = lineStart;
                    }
                }
                else if (findTag(line, settings) == Tag.ON) {
                    ranges.add(new TextRange(disabledFrom, lineStart));
                    disabledFrom = -1;
                }
                lineStart = lineEnd + 1;
            }
            if (disabledFrom >= 0) {
                ranges.add(new TextRange(disabledFrom, text.length()));
            }
        }
        return new MarkdownDisabledRanges(ranges);
    }

    List<TextRange> getRanges() {
        return myRanges;
    }

    boolean isEnabled(MarkdownTextChange change) {
        for (TextRange range : myRanges) {
            if (range.contains(change.startOffset())) {
                return false;
            }
        }
        return true;
    }

    boolean isEnabled(List<MarkdownTextChange> changes) {
        for (MarkdownTextChange change : changes) {
            if (!isEnabled(change)) {
                return false;
            }
        }
        return true;
    }

    private static Tag findTag(CharSequence line, CodeStyleSettings settings) {
        if (settings.FORMATTER_TAGS_ACCEPT_REGEXP) {
            Pattern onPattern = settings.getFormatterOnPattern();
            if (onPattern != null && onPattern.matcher(line).find()) {
                return Tag.ON;
            }
            Pattern offPattern = settings.getFormatterOffPattern();
            return offPattern != null && offPattern.matcher(line).find() ? Tag.OFF : Tag.NONE;
        }

        int on = findTag(line, settings.FORMATTER_ON_TAG);
        int off = findTag(line, settings.FORMATTER_OFF_TAG);
        if (on >= 0 && (off < 0 || on <= off)) {
            return Tag.ON;
        }
        return off >= 0 ? Tag.OFF : Tag.NONE;
    }

    private static int findTag(CharSequence line, String tag) {
        return tag.isEmpty() ? -1 : StringUtil.indexOfIgnoreCase(line, tag, 0);
    }

    private enum Tag {
        ON,
        OFF,
        NONE
    }
}
