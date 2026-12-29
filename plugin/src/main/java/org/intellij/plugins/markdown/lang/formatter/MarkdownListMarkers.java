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

import consulo.annotation.access.RequiredReadAction;
import consulo.document.util.TextRange;
import consulo.language.ast.IElementType;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiUtilCore;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.markdown.MarkdownLanguage;
import org.intellij.plugins.markdown.lang.MarkdownTokenTypes;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownTextUtil;
import org.intellij.plugins.markdown.lang.formatter.settings.MarkdownCodeStyle;
import org.intellij.plugins.markdown.lang.psi.impl.MarkdownListImpl;
import org.intellij.plugins.markdown.lang.psi.impl.MarkdownListItemImpl;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Finds the bullets of unordered lists and the delimiters of ordered lists which are not the ones of the settings.
 * <p>
 * All items of a list which has a part in the range are changed, so a list keeps one marker. Two adjacent lists which differ only in the
 * marker become one list. This changes the rendered result: a blank line between the two lists makes the merged list loose, and the numbers
 * of a merged ordered list continue, such as {@code 1. 2. 1) 2)} which is rendered as 1, 2, 3, 4.
 * <p>
 * The markers of a list are kept when a change makes a thematic break of a line, such as {@code + - -}, and when one of the changes is in
 * a range which a formatter tag disables.
 */
final class MarkdownListMarkers {
    private static final Pattern THEMATIC_BREAK = Pattern.compile("([-*_])(?:[ \\t]*\\1){2,}[ \\t]*");

    private MarkdownListMarkers() {
    }

    @RequiredReadAction
    static List<MarkdownTextChange> collectChanges(PsiFile file, CharSequence text, TextRange range, CodeStyleSettings settings) {
        CodeStyleValues values = settings.getValues(MarkdownLanguage.INSTANCE);
        Character bullet = values.get(MarkdownCodeStyle.UNORDERED_LIST_MARKER).getBullet();
        Character delimiter = values.get(MarkdownCodeStyle.ORDERED_LIST_MARKER).getDelimiter();
        if (bullet == null && delimiter == null) {
            return List.of();
        }

        List<List<MarkdownTextChange>> changesOfLists = new ArrayList<>();
        Map<Integer, List<Integer>> markersByLine = new HashMap<>();
        for (MarkdownListImpl list : PsiTreeUtil.findChildrenOfType(file, MarkdownListImpl.class)) {
            if (!range.intersectsStrict(list.getTextRange())) {
                continue;
            }
            List<MarkdownTextChange> changes = new ArrayList<>();
            for (MarkdownListItemImpl item : list.getItems()) {
                PsiElement marker = item.getMarkerElement();
                if (marker == null) {
                    continue;
                }
                int markerStart = getMarkerStart(marker);
                if (markerStart >= 0) {
                    markersByLine.computeIfAbsent(MarkdownTextUtil.getLineStart(text, markerStart), line -> new ArrayList<>())
                        .add(markerStart);
                }
                MarkdownTextChange change = createChange(marker, markerStart, bullet, delimiter);
                if (change != null) {
                    changes.add(change);
                }
            }
            if (!changes.isEmpty()) {
                changesOfLists.add(changes);
            }
        }

        MarkdownDisabledRanges disabledRanges = MarkdownDisabledRanges.of(text, settings);
        changesOfLists.removeIf(changes -> !disabledRanges.isEnabled(changes));
        dropListsWithThematicBreaks(changesOfLists, markersByLine, text);

        // a nested list is between the items of its parent
        List<MarkdownTextChange> result = new ArrayList<>();
        for (List<MarkdownTextChange> changes : changesOfLists) {
            result.addAll(changes);
        }
        result.sort(Comparator.comparingInt(MarkdownTextChange::startOffset));
        return result;
    }

    @RequiredReadAction
    private static @Nullable MarkdownTextChange createChange(
        PsiElement marker,
        int markerStart,
        @Nullable Character bullet,
        @Nullable Character delimiter
    ) {
        IElementType type = PsiUtilCore.getElementType(marker);
        int offset;
        Character expected;
        if (type == MarkdownTokenTypes.LIST_BULLET) {
            offset = markerStart;
            expected = bullet;
        }
        else if (type == MarkdownTokenTypes.LIST_NUMBER) {
            offset = getDelimiterOffset(marker);
            expected = delimiter;
        }
        else {
            return null;
        }
        if (expected == null || offset < 0) {
            return null;
        }
        char current = marker.getText().charAt(offset - marker.getTextRange().getStartOffset());
        return current == expected ? null : new MarkdownTextChange(offset, offset + 1, expected.toString());
    }

    @RequiredReadAction
    private static int getMarkerStart(PsiElement marker) {
        String text = marker.getText();
        int index = MarkdownTextUtil.skipWhitespace(text, 0, text.length());
        return index == text.length() ? -1 : marker.getTextRange().getStartOffset() + index;
    }

    @RequiredReadAction
    private static int getDelimiterOffset(PsiElement marker) {
        String text = marker.getText();
        int index = Math.max(text.lastIndexOf('.'), text.lastIndexOf(')'));
        return index < 0 ? -1 : marker.getTextRange().getStartOffset() + index;
    }

    /**
     * Drops all lists with a change on a line which becomes a thematic break, such as {@code + - -} with the dash as the marker.
     * A dropped list gets its markers back on the other lines too, so the check is repeated.
     */
    private static void dropListsWithThematicBreaks(
        List<List<MarkdownTextChange>> changesOfLists,
        Map<Integer, List<Integer>> markersByLine,
        CharSequence text
    ) {
        while (true) {
            Map<Integer, String> textByOffset = new HashMap<>();
            Set<Integer> changedLines = new HashSet<>();
            for (List<MarkdownTextChange> changes : changesOfLists) {
                for (MarkdownTextChange change : changes) {
                    textByOffset.put(change.startOffset(), change.text());
                    changedLines.add(MarkdownTextUtil.getLineStart(text, change.startOffset()));
                }
            }

            changedLines.removeIf(line -> !hasThematicBreak(markersByLine.getOrDefault(line, List.of()), textByOffset, text));
            if (changedLines.isEmpty()) {
                return;
            }
            changesOfLists.removeIf(changes -> hasChangeOnLine(changes, changedLines, text));
        }
    }

    private static boolean hasThematicBreak(List<Integer> markers, Map<Integer, String> textByOffset, CharSequence text) {
        for (int marker : markers) {
            StringBuilder line = new StringBuilder();
            int end = MarkdownTextUtil.getLineEnd(text, marker);
            for (int offset = marker; offset < end; offset++) {
                String changed = textByOffset.get(offset);
                if (changed == null) {
                    line.append(text.charAt(offset));
                }
                else {
                    line.append(changed);
                }
            }
            if (THEMATIC_BREAK.matcher(line).matches()) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasChangeOnLine(List<MarkdownTextChange> changes, Set<Integer> lines, CharSequence text) {
        for (MarkdownTextChange change : changes) {
            if (lines.contains(MarkdownTextUtil.getLineStart(text, change.startOffset()))) {
                return true;
            }
        }
        return false;
    }
}
