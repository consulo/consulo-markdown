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

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.ast.ASTNode;
import consulo.language.codeStyle.AbstractBlock;
import consulo.language.codeStyle.Block;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.DocumentBasedFormattingModel;
import consulo.language.codeStyle.FormattingContext;
import consulo.language.codeStyle.FormattingMode;
import consulo.language.codeStyle.FormattingModel;
import consulo.language.codeStyle.FormattingModelBuilder;
import consulo.language.codeStyle.Spacing;
import org.intellij.markdown.MarkdownLanguage;
import org.intellij.plugins.markdown.lang.MarkdownElementTypes;
import org.intellij.plugins.markdown.lang.formatter.blocks.special.MarkdownFileFormattingBlock;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The formatter of Markdown files.
 * <p>
 * The builders of a language and of its base languages are looked up together, and the first one is used. MDX is based on Markdown and has
 * a builder of its own, so this one has to come after it.
 */
@ExtensionImpl(order = "after MdxFormattingModelBuilder")
public class MarkdownFormattingModelBuilder implements FormattingModelBuilder {
    @Override
    public Language getLanguage() {
        return MarkdownLanguage.INSTANCE;
    }

    @Override
    public FormattingModel createModel(FormattingContext formattingContext) {
        CodeStyleSettings settings = formattingContext.getCodeStyleSettings();
        ASTNode node = formattingContext.getNode();
        if (formattingContext.getFormattingMode() != FormattingMode.REFORMAT) {
            // the indentation is a part of the structure of a document, so only a reformat moves lines: not a paste or a moved line
            return new DocumentBasedFormattingModel(new OpaqueBlock(node), settings, formattingContext.getContainingFile());
        }

        // the parser puts everything of a file into one element
        ASTNode content = node.findChildByType(MarkdownElementTypes.MARKDOWN_FILE);
        Block block = new MarkdownFileFormattingBlock(
            content == null ? node : content,
            settings.getValues(MarkdownLanguage.INSTANCE),
            MarkdownSpacingBuilder.create(settings),
            MarkdownDisabledRanges.of(node.getChars(), settings).getRanges()
        );

        return new MarkdownFormattingModel(block, settings, formattingContext.getContainingFile());
    }

    private static final class OpaqueBlock extends AbstractBlock {
        private OpaqueBlock(ASTNode node) {
            super(node, null, null);
        }

        @Override
        protected List<Block> buildChildren() {
            return List.of();
        }

        @Override
        public @Nullable Spacing getSpacing(@Nullable Block child1, Block child2) {
            return null;
        }

        @Override
        public boolean isLeaf() {
            return true;
        }
    }
}
