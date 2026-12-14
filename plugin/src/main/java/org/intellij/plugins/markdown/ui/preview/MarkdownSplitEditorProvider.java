package org.intellij.plugins.markdown.ui.preview;

import org.jspecify.annotations.Nullable;
import consulo.application.concurrent.coroutine.ReadLock;
import consulo.util.concurrent.coroutine.Coroutine;
import consulo.fileEditor.text.TextEditorRequest;
import consulo.fileEditor.FileEditorRequest;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import consulo.fileEditor.FileEditor;
import consulo.fileEditor.FileEditorProvider;
import consulo.fileEditor.TextEditor;
import consulo.fileEditor.TextEditorWithPreviewFactory;
import consulo.fileEditor.text.TextEditorProvider;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.action.ActionGroup;
import consulo.ui.ex.action.ActionManager;
import consulo.ui.ex.action.ActionToolbar;
import consulo.virtualFileSystem.VirtualFile;
import jakarta.annotation.Nonnull;
import jakarta.inject.Inject;
import org.intellij.plugins.markdown.lang.MarkdownFileType;
import org.intellij.plugins.markdown.ui.actions.styling.MarkdownActionGroup;

@ExtensionImpl
public class MarkdownSplitEditorProvider implements FileEditorProvider<TextEditorRequest>, DumbAware {
  private final TextEditorWithPreviewFactory myTextEditorWithPreviewFactory;

  @Inject
  public MarkdownSplitEditorProvider(TextEditorWithPreviewFactory textEditorWithPreviewFactory) {
    myTextEditorWithPreviewFactory = textEditorWithPreviewFactory;
  }

  @Override
  @SuppressWarnings("NullAway")
  public Coroutine<FileEditorRequest<VirtualFile>, @Nullable TextEditorRequest> acceptAsync() {
    // the cheap check goes first and needs no lock, the document of the text half is loaded under read lock
    return FileEditorProvider.<FileEditorRequest<VirtualFile>>acceptIf(
        request -> request.file().getFileType() == MarkdownFileType.INSTANCE ? request : null)
      .then(ReadLock.apply(TextEditorProvider::loadDocument));
  }

  @RequiredUIAccess
  @Nonnull
  @Override
  public FileEditor create(@Nonnull TextEditorRequest request) {
    Project project = request.project();
    VirtualFile virtualFile = request.file();
    ActionManager manager = ActionManager.getInstance();
    String id = MarkdownActionGroup.ID;
    ActionGroup action = (ActionGroup)manager.getAction(id);
    ActionToolbar actionToolbar = manager.createActionToolbar(id, action, true);
    return myTextEditorWithPreviewFactory.create((TextEditor)TextEditorProvider.getInstance().create(request),
                                                 new MarkdownPreviewFileEditor(project, virtualFile),
                                                 actionToolbar,
                                                 "MarkdownPreview");
  }

  @Nonnull
  @Override
  public String getEditorTypeId() {
    return "markdownPreview";
  }
}
