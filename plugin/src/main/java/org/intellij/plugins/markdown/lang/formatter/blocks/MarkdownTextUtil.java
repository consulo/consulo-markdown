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
package org.intellij.plugins.markdown.lang.formatter.blocks;

import consulo.document.util.TextRange;
import consulo.util.lang.StringUtil;
import org.intellij.markdown.html.CommonDefs;

import java.util.ArrayList;
import java.util.List;

/**
 * Text utilities used by the Markdown formatter to perform accurate formatting and reflow of text.
 */
public final class MarkdownTextUtil {
    /**
     * How many columns a tab takes for the structure of a document, whatever the settings of the editor are.
     */
    public static final int MARKDOWN_TAB_SIZE = 4;
    /**
     * With more columns before it, a line does not begin a list, a quote and so on.
     */
    public static final int MAX_BLOCK_INDENT = 3;

    private static final int MIN_ORDERED_LIST_MARKER_LENGTH = 2;
    private static final int MAX_ORDERED_LIST_MARKER_LENGTH = 10;

    private MarkdownTextUtil() {
    }

    /**
     * Checks for a whitespace that separates words in a reflowed paragraph. Only these characters may stay between two blocks.
     */
    public static boolean isFormatterWhitespace(char c) {
        return c == ' ' || c == '\t' || c == '\n';
    }

    /**
     * @return {@code true} for a no-break space too, {@link Character#isWhitespace(char)} does not count it
     */
    public static boolean isAnyWhitespace(char c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c);
    }

    public static boolean isBlank(CharSequence text) {
        return getTrimmedRange(text).isEmpty();
    }

    /**
     * @return the range of the text without the whitespace around it, empty if there is only whitespace
     */
    public static TextRange getTrimmedRange(CharSequence text) {
        int end = text.length();
        while (end > 0 && isFormatterWhitespace(text.charAt(end - 1))) {
            end--;
        }
        return new TextRange(skipWhitespace(text, 0, end), end);
    }

    /**
     * @return the offset of the first character after the start which is no whitespace, or the end
     */
    public static int skipWhitespace(CharSequence text, int start, int end) {
        int offset = start;
        while (offset < end && isFormatterWhitespace(text.charAt(offset))) {
            offset++;
        }
        return offset;
    }

    /**
     * @return the ranges of the words of the text
     */
    public static List<TextRange> splitTextForWrapping(CharSequence text) {
        List<TextRange> result = new ArrayList<>();
        int start = -1;
        for (int i = 0; i < text.length(); i++) {
            if (!isFormatterWhitespace(text.charAt(i))) {
                if (start == -1) {
                    start = i;
                }
            }
            else if (start != -1) {
                result.add(new TextRange(start, i));
                start = -1;
            }
        }
        if (start != -1) {
            result.add(new TextRange(start, text.length()));
        }
        return result;
    }

    /**
     * @return the column of an offset in a line, for the structure of a document
     */
    public static int getColumn(CharSequence text, int lineStart, int offset) {
        int column = 0;
        for (int i = lineStart; i < offset; i++) {
            column = getNextColumn(text.charAt(i), column);
        }
        return column;
    }

    public static int getNextColumn(char c, int column) {
        return c == '\t' ? column + MARKDOWN_TAB_SIZE - column % MARKDOWN_TAB_SIZE : column + 1;
    }

    public static int getLineStart(CharSequence text, int offset) {
        for (int i = offset; i > 0; i--) {
            if (text.charAt(i - 1) == '\n') {
                return i;
            }
        }
        return 0;
    }

    public static int getLineEnd(CharSequence text, int offset) {
        int end = StringUtil.indexOf(text, '\n', offset);
        return end < 0 ? text.length() : end;
    }

    public static boolean hasSeveralWords(CharSequence text) {
        int end = text.length();
        while (end > 0 && CommonDefs.isWhitespace(text.charAt(end - 1))) {
            end--;
        }
        int start = 0;
        while (start < end && CommonDefs.isWhitespace(text.charAt(start))) {
            start++;
        }
        for (int i = start; i < end; i++) {
            if (isFormatterWhitespace(text.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    public static boolean isPunctuation(CharSequence word) {
        for (int i = 0; i < word.length(); i++) {
            if (!CommonDefs.isPunctuation(word.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Checks for a word which would begin an ordered list at the start of a line.
     */
    public static boolean isOrderedListMarker(CharSequence word) {
        int length = word.length();
        if (length < MIN_ORDERED_LIST_MARKER_LENGTH || length > MAX_ORDERED_LIST_MARKER_LENGTH) {
            return false;
        }
        char last = word.charAt(length - 1);
        if (last != '.' && last != ')') {
            return false;
        }
        for (int i = 0; i < length - 1; i++) {
            char c = word.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }
}
