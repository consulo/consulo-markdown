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
package org.intellij.plugins.markdown.lang.formatter;

import java.util.List;

/**
 * A replacement of a part of the text of a file. An empty range is an insertion.
 *
 * @author VISTALL
 * @since 2026-12-29
 */
record MarkdownTextChange(int startOffset, int endOffset, String text) {
    /**
     * @param changes sorted by their offsets, not overlapping, all of them with offsets of the given text
     */
    static String applyAll(CharSequence text, List<MarkdownTextChange> changes) {
        StringBuilder result = new StringBuilder(text.length());
        int offset = 0;
        for (MarkdownTextChange change : changes) {
            result.append(text, offset, change.startOffset()).append(change.text());
            offset = change.endOffset();
        }
        return result.append(text, offset, text.length()).toString();
    }

    /**
     * @return how much longer the text becomes, negative if it becomes shorter
     */
    int getLengthDelta() {
        return text.length() - (endOffset - startOffset);
    }
}
