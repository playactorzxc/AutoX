package org.autojs.autojs.ui.main.web;

/**
 * 由 Kotlin 文件 {@code DocumentSource.kt} 转换而来。
 */
public enum DocumentSource {

    DOC_V1("在线文档", "https://autox-community.github.io/AutoX_Docs/");
    //DOC_V1_LOCAL("本地文档", "docs/v1", true)

    private final String sourceName;
    private final String uri;
    private final boolean isLocal;

    DocumentSource(String sourceName, String uri) {
        this(sourceName, uri, false);
    }

    DocumentSource(String sourceName, String uri, boolean isLocal) {
        this.sourceName = sourceName;
        this.uri = uri;
        this.isLocal = isLocal;
    }

    public String getSourceName() {
        return sourceName;
    }

    public String getUri() {
        return uri;
    }

    public boolean isLocal() {
        return isLocal;
    }
}
