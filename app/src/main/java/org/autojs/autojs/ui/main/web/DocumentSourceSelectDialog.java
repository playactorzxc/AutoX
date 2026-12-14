package org.autojs.autojs.ui.main.web;

import android.webkit.WebView;

import com.afollestad.materialdialogs.MaterialDialog;

import java.util.ArrayList;
import java.util.List;

/**
 * 由 Kotlin 文件 {@code DocumentSourceSelectDialog.kt} 转换而来。
 */
public class DocumentSourceSelectDialog {

    private final WebView webView;
    private final DocumentSource[] documentSources;
    private DocumentSource select;
    private final MaterialDialog.Builder dialogBuilder;

    public DocumentSourceSelectDialog(WebView webView) {
        this.webView = webView;
        this.documentSources = DocumentSource.values();
        this.dialogBuilder = new MaterialDialog.Builder(webView.getContext())
                .title("选择文档源")
                .items(sourceNames())
                .itemsCallback((dialog, view, which, item) -> {
                    select = documentSources[which];
                })
                .dismissListener(dialog -> switchDocument());

        String name = EditorAppManager.getSaveStatus(webView.getContext())
                .getString(EditorAppManager.DocumentSourceKEY, DocumentSource.DOC_V1.name());
        DocumentSource documentSource = DocumentSource.valueOf(name);
        int i = lastIndexOf(documentSource);
        dialogBuilder.itemsCallbackSingleChoice(i == -1 ? 0 : i, (dialog, view, which, item) -> {
            select = documentSources[which];
            return true;
        });
    }

    private List<String> sourceNames() {
        List<String> names = new ArrayList<>(documentSources.length);
        for (DocumentSource source : documentSources) {
            names.add(source.getSourceName());
        }
        return names;
    }

    private int lastIndexOf(DocumentSource source) {
        for (int i = documentSources.length - 1; i >= 0; i--) {
            if (documentSources[i] == source) {
                return i;
            }
        }
        return -1;
    }

    private void switchDocument() {
        DocumentSource documentSource = select;
        if (documentSource == null) {
            return;
        }
        EditorAppManager.switchDocument(webView, documentSource);
    }

    public MaterialDialog show() {
        return dialogBuilder.show();
    }
}
