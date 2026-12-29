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
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.markdown.MarkdownLanguage;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownTextUtil;
import org.intellij.plugins.markdown.lang.formatter.settings.MarkdownCodeStyle;
import org.intellij.plugins.markdown.lang.formatter.settings.TableStyle;
import org.intellij.plugins.markdown.lang.psi.impl.MarkdownTableImpl;
import org.intellij.plugins.markdown.lang.psi.impl.MarkdownTableRowImpl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Rewrites the cells of tables and of their separator rows in the style of the settings. A column of an aligned table becomes as wide as
 * the text of its widest cell needs.
 */
final class MarkdownTableFormatter {
    private static final char PIPE = '|';
    private static final int MIN_SEPARATOR_WIDTH = 3;

    private MarkdownTableFormatter() {
    }

    @RequiredReadAction
    static List<MarkdownTextChange> collectChanges(PsiFile file, CharSequence text, TextRange range, CodeStyleSettings settings) {
        CodeStyleValues values = settings.getValues(MarkdownLanguage.INSTANCE);
        if (!values.get(MarkdownCodeStyle.FORMAT_TABLES)) {
            return List.of();
        }
        TableStyle style = values.get(MarkdownCodeStyle.TABLE_STYLE);
        int tabSize = values.get(StandardCodeStyle.TAB_SIZE);
        MarkdownDisabledRanges disabledRanges = MarkdownDisabledRanges.of(text, settings);

        List<MarkdownTextChange> changes = new ArrayList<>();
        for (MarkdownTableImpl table : PsiTreeUtil.findChildrenOfType(file, MarkdownTableImpl.class)) {
            if (range.intersects(table.getTextRange())) {
                List<MarkdownTextChange> tableChanges = collectTableChanges(table, text, style, tabSize);
                if (disabledRanges.isEnabled(tableChanges)) {
                    changes.addAll(tableChanges);
                }
            }
        }
        changes.sort(Comparator.comparingInt(MarkdownTextChange::startOffset));
        return changes;
    }

    @RequiredReadAction
    private static List<MarkdownTextChange> collectTableChanges(MarkdownTableImpl table, CharSequence text, TableStyle style, int tabSize) {
        PsiElement separatorRow = table.getSeparatorRow();
        List<MarkdownTableRowImpl> tableRows = table.getRows();
        if (separatorRow == null || tableRows.isEmpty()) {
            return List.of();
        }
        List<TextRange> separatorCells = getSeparatorCells(separatorRow.getTextRange(), text);
        List<Row> rows = new ArrayList<>();
        for (MarkdownTableRowImpl row : tableRows) {
            rows.add(new Row(row.getCellRanges(separatorCells.size()), text));
        }

        List<MarkdownTextChange> changes = new ArrayList<>();
        // the first row is the header, it has all the columns
        int columnCount = rows.getFirst().getCellCount();
        for (int column = 0; column < columnCount; column++) {
            List<Cell> cells = new ArrayList<>();
            for (Row row : rows) {
                if (column < row.getCellCount()) {
                    cells.add(row.startCell(column, tabSize));
                }
            }

            TextRange separatorRange = separatorCells.get(column);
            String separator = separatorRange.subSequence(text).toString();
            CellAlignment alignment = getAlignment(separator);
            boolean isSeparatorAfterPipe = isAfterPipe(separatorRange, column, text);
            int width = style == TableStyle.ALIGNED ? getColumnWidth(cells, tabSize) : 0;
            if (!isSeparatorAfterPipe) {
                width = Math.max(width, MIN_SEPARATOR_WIDTH + 1);
            }
            for (Cell cell : cells) {
                String content = isAfterPipe(cell.range(), column, text)
                    ? buildCell(cell, width, alignment, style, tabSize)
                    : buildCellWithoutPipe(cell, width, style, tabSize);
                if (!isBeforePipe(cell.range(), text)) {
                    content = content.stripTrailing();
                }
                cell.row().finishCell(content);
                addChange(cell.range(), cell.text(), content, changes);
            }
            String newSeparator = isSeparatorAfterPipe
                ? buildSeparator(alignment, width, style)
                : buildSeparator(alignment, width - 1, style).stripLeading();
            if (!isBeforePipe(separatorRange, text)) {
                newSeparator = newSeparator.stripTrailing();
            }
            addChange(separatorRange, separator, newSeparator, changes);
        }
        return changes;
    }

    /**
     * The first cell of a row can be at the start of a line, without a pipe before it.
     */
    private static boolean isAfterPipe(TextRange cell, int column, CharSequence text) {
        return column > 0 || cell.getStartOffset() > 0 && text.charAt(cell.getStartOffset() - 1) == PIPE;
    }

    private static boolean isBeforePipe(TextRange cell, CharSequence text) {
        return cell.getEndOffset() < text.length() && text.charAt(cell.getEndOffset()) == PIPE;
    }

    /**
     * A space before the text would change the indentation of the line: the text of a list item would begin in another column, and four
     * spaces make code of the line.
     */
    private static String buildCellWithoutPipe(Cell cell, int width, TableStyle style, int tabSize) {
        String content = cell.content();
        return switch (style) {
            case COMPACT -> content + " ";
            case TIGHT -> content;
            case ALIGNED ->
                content + " ".repeat(Math.max(width - 1 - MarkdownTextWidth.getWidth(content, cell.startColumn(), tabSize), 1));
        };
    }

    private static void addChange(TextRange range, String oldText, String newText, List<MarkdownTextChange> changes) {
        if (!oldText.equals(newText)) {
            changes.add(new MarkdownTextChange(range.getStartOffset(), range.getEndOffset(), newText));
        }
    }

    /**
     * The separator row is one element. In a list and in a quote it has the prefix of its line too.
     */
    private static List<TextRange> getSeparatorCells(TextRange row, CharSequence text) {
        int start = row.getStartOffset();
        int end = row.getEndOffset();
        while (start < end && (MarkdownTextUtil.isAnyWhitespace(text.charAt(start)) || text.charAt(start) == '>')) {
            start++;
        }
        while (end > start && MarkdownTextUtil.isAnyWhitespace(text.charAt(end - 1))) {
            end--;
        }
        if (start < end && text.charAt(start) == PIPE) {
            start++;
        }
        if (end > start && text.charAt(end - 1) == PIPE) {
            end--;
        }

        List<TextRange> cells = new ArrayList<>();
        int cellStart = start;
        for (int offset = start; offset < end; offset++) {
            if (text.charAt(offset) == PIPE) {
                cells.add(new TextRange(cellStart, offset));
                cellStart = offset + 1;
            }
        }
        cells.add(new TextRange(cellStart, end));
        return cells;
    }

    private static CellAlignment getAlignment(String separator) {
        int first = separator.indexOf(':');
        if (first < 0) {
            return CellAlignment.NONE;
        }
        if (first != separator.lastIndexOf(':')) {
            return CellAlignment.CENTER;
        }
        for (int i = 0; i < first; i++) {
            if (separator.charAt(i) != ' ') {
                return CellAlignment.RIGHT;
            }
        }
        return CellAlignment.LEFT;
    }

    private static int getColumnWidth(List<Cell> cells, int tabSize) {
        boolean blank = true;
        for (Cell cell : cells) {
            blank &= MarkdownTextUtil.isBlank(cell.text());
        }
        // a column without any text keeps its width
        int width = 1;
        for (Cell cell : cells) {
            int cellWidth = blank
                ? MarkdownTextWidth.getWidth(cell.text(), cell.startColumn(), tabSize)
                : MarkdownTextWidth.getWidth(cell.content(), cell.startColumn() + 1, tabSize) + 2;
            width = Math.max(width, cellWidth);
        }
        return width;
    }

    private static String buildSeparator(CellAlignment alignment, int width, TableStyle style) {
        return switch (style) {
            case COMPACT -> " " + buildShortSeparator(alignment) + " ";
            case TIGHT -> buildShortSeparator(alignment);
            case ALIGNED -> switch (alignment) {
                case NONE -> "-".repeat(width);
                case LEFT -> ":" + "-".repeat(Math.max(width - 1, 1));
                case RIGHT -> "-".repeat(Math.max(width - 1, 1)) + ":";
                case CENTER -> ":" + "-".repeat(Math.max(width - 2, 1)) + ":";
            };
        };
    }

    private static String buildShortSeparator(CellAlignment alignment) {
        return switch (alignment) {
            case NONE -> "---";
            case LEFT -> ":---";
            case RIGHT -> "---:";
            case CENTER -> ":---:";
        };
    }

    private static String buildCell(Cell cell, int width, CellAlignment alignment, TableStyle style, int tabSize) {
        String content = cell.content();
        return switch (style) {
            case COMPACT -> content.isEmpty() ? " " : " " + content + " ";
            case TIGHT -> content;
            case ALIGNED -> {
                if (content.indexOf('\t') >= 0) {
                    yield buildAlignedCellWithTabs(content, cell.startColumn(), width, alignment, tabSize);
                }
                int padding = Math.max(width - MarkdownTextWidth.getWidth(content, 0, tabSize), 0);
                int left = switch (alignment) {
                    case NONE, LEFT -> 1;
                    case RIGHT -> Math.max(padding - 1, 0);
                    case CENTER -> padding / 2;
                };
                int right = switch (alignment) {
                    case NONE, LEFT -> Math.max(padding - 1, 0);
                    case RIGHT -> 1;
                    case CENTER -> padding - left;
                };
                yield " ".repeat(left) + content + " ".repeat(right);
            }
        };
    }

    /**
     * The width of a tab depends on the column it starts in, so every place the text can have in the cell is tried.
     */
    private static String buildAlignedCellWithTabs(String content, int startColumn, int width, CellAlignment alignment, int tabSize) {
        int bestLeft = 1;
        int bestRight = Math.max(width - 1 - MarkdownTextWidth.getWidth(content, startColumn + 1, tabSize), 1);
        if (alignment == CellAlignment.RIGHT || alignment == CellAlignment.CENTER) {
            for (int left = 2; left < width; left++) {
                int right = width - left - MarkdownTextWidth.getWidth(content, startColumn + left, tabSize);
                if (right >= 1 && (alignment == CellAlignment.RIGHT || Math.abs(left - right) < Math.abs(bestLeft - bestRight))) {
                    bestLeft = left;
                    bestRight = right;
                }
            }
        }
        return " ".repeat(bestLeft) + content + " ".repeat(bestRight);
    }

    private enum CellAlignment {
        NONE,
        LEFT,
        RIGHT,
        CENTER
    }

    /**
     * @param text        the cell as it is written, with the spaces around the text
     * @param startColumn the column the cell starts in after the cells before it were rewritten
     */
    private record Cell(Row row, TextRange range, String text, int startColumn) {
        String content() {
            return MarkdownTextUtil.getTrimmedRange(text).substring(text);
        }
    }

    /**
     * A row which is rewritten from the left to the right.
     */
    private static final class Row {
        private final List<TextRange> myCells;
        private final CharSequence myText;
        private final StringBuilder myNewLine = new StringBuilder();

        private Row(List<TextRange> cells, CharSequence text) {
            myCells = cells;
            myText = text;
        }

        private int getCellCount() {
            return myCells.size();
        }

        private Cell startCell(int column, int tabSize) {
            TextRange range = myCells.get(column);
            int previousEnd = column == 0
                ? MarkdownTextUtil.getLineStart(myText, range.getStartOffset())
                : myCells.get(column - 1).getEndOffset();
            myNewLine.append(myText, previousEnd, range.getStartOffset());
            int startColumn = MarkdownTextWidth.getWidth(myNewLine.toString(), 0, tabSize);
            return new Cell(this, range, range.subSequence(myText).toString(), startColumn);
        }

        private void finishCell(String content) {
            myNewLine.append(content);
        }
    }
}
