package org.autojs.autojs.network.entity;

import com.google.gson.annotations.SerializedName;

import java.util.Objects;

public class Asset {

    @SerializedName("browser_download_url")
    private final String browserDownloadUrl;
    @SerializedName("content_type")
    private final String contentType;
    @SerializedName("created_at")
    private final String createdAt;
    @SerializedName("download_count")
    private final int downloadCount;
    @SerializedName("id")
    private final int id;
    @SerializedName("label")
    private final String label;
    @SerializedName("name")
    private final String name;
    @SerializedName("node_id")
    private final String nodeId;
    @SerializedName("size")
    private final int size;
    @SerializedName("state")
    private final String state;
    @SerializedName("updated_at")
    private final String updatedAt;
    @SerializedName("uploader")
    private final Uploader uploader;
    @SerializedName("url")
    private final String url;

    public Asset(String browserDownloadUrl, String contentType, String createdAt, int downloadCount,
                 int id, String label, String name, String nodeId, int size, String state,
                 String updatedAt, Uploader uploader, String url) {
        this.browserDownloadUrl = browserDownloadUrl;
        this.contentType = contentType;
        this.createdAt = createdAt;
        this.downloadCount = downloadCount;
        this.id = id;
        this.label = label;
        this.name = name;
        this.nodeId = nodeId;
        this.size = size;
        this.state = state;
        this.updatedAt = updatedAt;
        this.uploader = uploader;
        this.url = url;
    }

    public String getBrowserDownloadUrl() {
        return browserDownloadUrl;
    }

    public String getContentType() {
        return contentType;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public int getDownloadCount() {
        return downloadCount;
    }

    public int getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public String getName() {
        return name;
    }

    public String getNodeId() {
        return nodeId;
    }

    public int getSize() {
        return size;
    }

    public String getState() {
        return state;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public Uploader getUploader() {
        return uploader;
    }

    public String getUrl() {
        return url;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Asset asset = (Asset) o;
        return downloadCount == asset.downloadCount
                && id == asset.id
                && size == asset.size
                && Objects.equals(browserDownloadUrl, asset.browserDownloadUrl)
                && Objects.equals(contentType, asset.contentType)
                && Objects.equals(createdAt, asset.createdAt)
                && Objects.equals(label, asset.label)
                && Objects.equals(name, asset.name)
                && Objects.equals(nodeId, asset.nodeId)
                && Objects.equals(state, asset.state)
                && Objects.equals(updatedAt, asset.updatedAt)
                && Objects.equals(uploader, asset.uploader)
                && Objects.equals(url, asset.url);
    }

    @Override
    public int hashCode() {
        int result = browserDownloadUrl != null ? browserDownloadUrl.hashCode() : 0;
        result = 31 * result + (contentType != null ? contentType.hashCode() : 0);
        result = 31 * result + (createdAt != null ? createdAt.hashCode() : 0);
        result = 31 * result + downloadCount;
        result = 31 * result + id;
        result = 31 * result + (label != null ? label.hashCode() : 0);
        result = 31 * result + (name != null ? name.hashCode() : 0);
        result = 31 * result + (nodeId != null ? nodeId.hashCode() : 0);
        result = 31 * result + size;
        result = 31 * result + (state != null ? state.hashCode() : 0);
        result = 31 * result + (updatedAt != null ? updatedAt.hashCode() : 0);
        result = 31 * result + (uploader != null ? uploader.hashCode() : 0);
        result = 31 * result + (url != null ? url.hashCode() : 0);
        return result;
    }

    @Override
    public String toString() {
        return "Asset(browserDownloadUrl=" + browserDownloadUrl
                + ", contentType=" + contentType
                + ", createdAt=" + createdAt
                + ", downloadCount=" + downloadCount
                + ", id=" + id
                + ", label=" + label
                + ", name=" + name
                + ", nodeId=" + nodeId
                + ", size=" + size
                + ", state=" + state
                + ", updatedAt=" + updatedAt
                + ", uploader=" + uploader
                + ", url=" + url
                + ")";
    }
}
