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

import java.text.BreakIterator;
import java.util.Locale;

/**
 * How many columns of a monospaced font a text takes.
 */
final class MarkdownTextWidth {
    private MarkdownTextWidth() {
    }

    /**
     * @param startColumn the column the text starts in, the width of a tab depends on it
     */
    static int getWidth(String text, int startColumn, int tabSize) {
        // A visible character may consist of many code points: a family joined from several people, a thumb with the color of the skin,
        // the two letters of a flag. Its width is the one of its base, everything after it is drawn in the same place
        BreakIterator iterator = BreakIterator.getCharacterInstance(Locale.ROOT);
        iterator.setText(text);
        int size = Math.max(tabSize, 1);
        int width = 0;
        int start = iterator.first();
        for (int end = iterator.next(); end != BreakIterator.DONE; end = iterator.next()) {
            int codePoint = text.codePointAt(start);
            width += codePoint == '\t' ? size - (startColumn + width) % size : getWidth(codePoint);
            start = end;
        }
        return width;
    }

    private static int getWidth(int codePoint) {
        if (codePoint >= 0x20 && codePoint <= 0x7E) {
            return 1;
        }
        if (codePoint < 0x20 || isZeroWidth(codePoint)) {
            return 0;
        }
        return isFullWidth(codePoint) ? 2 : 1;
    }

    /**
     * Combining marks, variation selectors, joiners do not take a column.
     */
    private static boolean isZeroWidth(int codePoint) {
        int type = Character.getType(codePoint);
        return type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK || type == Character.FORMAT;
    }

    /**
     * Based on <a href="https://unicode.org/Public/UNIDATA/EastAsianWidth.txt">EastAsianWidth.txt</a> and the common blocks of emoji.
     */
    private static boolean isFullWidth(int codePoint) {
        return codePoint >= 0x1100 && (
            codePoint <= 0x115F                                       // Hangul Jamo
                || codePoint == 0x2329 || codePoint == 0x232A         // Angle Brackets
                || isBetween(codePoint, 0x231A, 0x231B)               // Watch, Hourglass
                || isBetween(codePoint, 0x23E9, 0x23EC)               // Media controls
                || codePoint == 0x23F0 || codePoint == 0x23F3         // Alarm Clock, Hourglass Not Done
                || isBetween(codePoint, 0x25FD, 0x25FE)               // Medium White/Black Square
                || isBetween(codePoint, 0x2600, 0x27BF)               // Misc Symbols, Dingbats
                || isBetween(codePoint, 0x2B05, 0x2B07)               // Heavy Arrows
                || isBetween(codePoint, 0x2B1B, 0x2B1C)               // Black/White Large Square
                || codePoint == 0x2B50 || codePoint == 0x2B55         // White Medium Star, Heavy Large Circle
                || isBetween(codePoint, 0x2E80, 0x3247) && codePoint != 0x303F // CJK Radicals Supplement .. Enclosed CJK
                || isBetween(codePoint, 0x3250, 0x4DBF)               // Enclosed CJK .. CJK Extension A
                || isBetween(codePoint, 0x4E00, 0xA4C6)               // CJK Unified Ideographs .. Yi Radicals
                || isBetween(codePoint, 0xA960, 0xA97C)               // Hangul Jamo Extended-A
                || isBetween(codePoint, 0xAC00, 0xD7A3)               // Hangul Syllables
                || isBetween(codePoint, 0xF900, 0xFAFF)               // CJK Compatibility Ideographs
                || isBetween(codePoint, 0xFE10, 0xFE19)               // Vertical Forms
                || isBetween(codePoint, 0xFE30, 0xFE6B)               // CJK Compatibility Forms .. Small Forms
                || isBetween(codePoint, 0xFF01, 0xFF60)               // Fullwidth Forms
                || isBetween(codePoint, 0xFFE0, 0xFFE6)               // Fullwidth Signs
                || isBetween(codePoint, 0x1B000, 0x1B122)             // Kana Supplement, Kana Extended-A
                || codePoint == 0x1F0CF                               // Playing Card Black Joker
                || codePoint == 0x1F18E                               // Negative Squared AB
                || isBetween(codePoint, 0x1F191, 0x1F19A)             // Squared CL .. Squared VS
                || isBetween(codePoint, 0x1F1E6, 0x1F1FF)             // Regional Indicators, halves of flags
                || isBetween(codePoint, 0x1F200, 0x1F251)             // Enclosed Ideographic Supplement
                || isBetween(codePoint, 0x1F300, 0x1F5FF)             // Misc Symbols and Pictographs
                || isBetween(codePoint, 0x1F600, 0x1F64F)             // Emoticons
                || isBetween(codePoint, 0x1F680, 0x1F6FF)             // Transport and Map
                || isBetween(codePoint, 0x1F7E0, 0x1F7EB)             // Large colored circles and squares
                || codePoint == 0x1F7F0                               // Heavy Equals Sign
                || isBetween(codePoint, 0x1F900, 0x1F9FF)             // Supplemental Symbols and Pictographs
                || isBetween(codePoint, 0x1FA70, 0x1FAFF)             // Symbols and Pictographs Extended-A
                || isBetween(codePoint, 0x20000, 0x3FFFD)             // CJK Extension B .. Tertiary Ideographic Plane
        );
    }

    private static boolean isBetween(int codePoint, int first, int last) {
        return codePoint >= first && codePoint <= last;
    }
}
