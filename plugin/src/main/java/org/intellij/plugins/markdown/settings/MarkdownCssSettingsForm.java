package org.intellij.plugins.markdown.settings;

import consulo.application.ReadAction;
import consulo.codeEditor.*;
import consulo.colorScheme.EditorColorsManager;
import consulo.component.util.pointer.NamedPointer;
import consulo.disposer.Disposable;
import consulo.document.Document;
import consulo.language.Language;
import consulo.language.LanguageRegistry;
import consulo.language.editor.highlight.HighlighterFactory;
import consulo.ui.color.ColorValue;
import consulo.ui.ex.awt.JBCheckBox;
import consulo.ui.util.ColorValueUtil;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;

public class MarkdownCssSettingsForm implements MarkdownCssSettings.Holder, Disposable {
    private final NamedPointer<Language> myCSSLanguage;

    private JPanel myMainPanel;
    private JBCheckBox myCssFromURIEnabled;
    private JTextField myCssURI;
    private JBCheckBox myApplyCustomCssText;
    private JPanel myEditorPanel;

    @Nonnull
    private String myCssText = "";
    @Nullable
    private Editor myEditor;
    @Nonnull
    private final ActionListener myUpdateListener;

    public MarkdownCssSettingsForm(LanguageRegistry languageRegistry) {
        myCSSLanguage = languageRegistry.createLanguagePointer("CSS");

        myUpdateListener = e -> {
            myCssURI.setEnabled(myCssFromURIEnabled.isSelected());
            if (myEditor instanceof EditorEx editorEx && !editorEx.isDisposed()) {
                boolean canEditCss = myApplyCustomCssText.isSelected();

                editorEx.getDocument().setReadOnly(!canEditCss);
                editorEx.getSettings().setCaretRowShown(canEditCss);

                ColorValue baseColor = editorEx.getColorsScheme().getDefaultBackground();
                if (canEditCss) {
                    editorEx.setBackgroundColor(baseColor);
                }
                else {
                    editorEx.setBackgroundColor(
                        ColorValueUtil.isDark(baseColor)
                            ? ColorValueUtil.brighter(baseColor)
                            : ColorValueUtil.darker(baseColor)
                    );
                }
            }
        };
        myCssFromURIEnabled.addActionListener(myUpdateListener);
        myApplyCustomCssText.addActionListener(myUpdateListener);
    }

    public JComponent getComponent() {
        return myMainPanel;
    }

    private void createUIComponents() {
        myEditorPanel = new JPanel(new BorderLayout());

        myEditor = createEditor();
        myEditorPanel.add(myEditor.getComponent(), BorderLayout.CENTER);
    }

    @Nonnull
    private Editor createEditor() {
        EditorFactory editorFactory = EditorFactory.getInstance();
        Document editorDocument = editorFactory.createDocument("");
        EditorEx editor = (EditorEx) editorFactory.createEditor(editorDocument);
        fillEditorSettings(editor.getSettings());
        setHighlighting(editor);
        return editor;
    }

    private void setHighlighting(EditorEx editor) {
        Language language = myCSSLanguage.get();
        if (language == null) {
            return;
        }
        EditorHighlighter editorHighlighter =
            HighlighterFactory.createHighlighter(language.getAssociatedFileType(), EditorColorsManager.getInstance().getGlobalScheme(), null);
        editor.setHighlighter(editorHighlighter);
    }

    private static void fillEditorSettings(EditorSettings editorSettings) {
        editorSettings.setWhitespacesShown(false);
        editorSettings.setLineMarkerAreaShown(false);
        editorSettings.setIndentGuidesShown(false);
        editorSettings.setLineNumbersShown(true);
        editorSettings.setFoldingOutlineShown(false);
        editorSettings.setAdditionalColumnsCount(1);
        editorSettings.setAdditionalLinesCount(1);
        editorSettings.setUseSoftWraps(false);
    }

    @Override
    public void setMarkdownCssSettings(@Nonnull MarkdownCssSettings settings) {
        myCssFromURIEnabled.setSelected(settings.isUriEnabled());
        myCssURI.setText(settings.getStylesheetUri());
        myApplyCustomCssText.setSelected(settings.isTextEnabled());
        myCssText = settings.getStylesheetText();
        if (myEditor != null && !myEditor.isDisposed()) {
      /*ApplicationManager.getApplication().runWriteAction(new Runnable()
            {
				@Override
				public void run()
				{
					myEditor.getDocument().setText(myCssText);
				}
			});*/
        }

        //noinspection ConstantConditions
        myUpdateListener.actionPerformed(null);
    }

    @Nonnull
    @Override
    public MarkdownCssSettings getMarkdownCssSettings() {
        Editor editor = myEditor;
        if (editor != null && !editor.isDisposed()) {
            myCssText = ReadAction.compute(() -> editor.getDocument().getText());
        }
        return new MarkdownCssSettings(myCssFromURIEnabled.isSelected(), myCssURI.getText(), myApplyCustomCssText.isSelected(), myCssText);
    }

    @Override
    public void dispose() {
        if (myEditor != null && !myEditor.isDisposed()) {
            EditorFactory.getInstance().releaseEditor(myEditor);
        }
        myEditor = null;
    }
}
