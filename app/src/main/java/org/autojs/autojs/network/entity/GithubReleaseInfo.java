package org.autojs.autojs.network.entity;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Objects;

public class GithubReleaseInfo {

    @SerializedName("assets")
    private final List<Asset> assets;
    @SerializedName("assets_url")
    private final String assetsUrl;
    @SerializedName("author")
    private final Author author;
    @SerializedName("body")
    private final String body;
    @SerializedName("created_at")
    private final String createdAt;
    @SerializedName("draft")
    private final boolean draft;
    @SerializedName("html_url")
    private final String htmlUrl;
    @SerializedName("id")
    private final int id;
    @SerializedName("mentions_count")
    private final int mentionsCount;
    @SerializedName("name")
    private final String name;
    @SerializedName("node_id")
    private final String nodeId;
    @SerializedName("prerelease")
    private final boolean prerelease;
    @SerializedName("published_at")
    private final String publishedAt;
    @SerializedName("tag_name")
    private final String tagName;
    @SerializedName("tarball_url")
    private final String tarballUrl;
    @SerializedName("target_commitish")
    private final String targetCommitish;
    @SerializedName("upload_url")
    private final String uploadUrl;
    @SerializedName("url")
    private final String url;
    @SerializedName("zipball_url")
    private final String zipballUrl;

    public GithubReleaseInfo(List<Asset> assets, String assetsUrl, Author author, String body,
                             String createdAt, boolean draft, String htmlUrl, int id,
                             int mentionsCount, String name, String nodeId, boolean prerelease,
                             String publishedAt, String tagName, String tarballUrl,
                             String targetCommitish, String uploadUrl, String url,
                             String zipballUrl) {
        this.assets = assets;
        this.assetsUrl = assetsUrl;
        this.author = author;
        this.body = body;
        this.createdAt = createdAt;
        this.draft = draft;
        this.htmlUrl = htmlUrl;
        this.id = id;
        this.mentionsCount = mentionsCount;
        this.name = name;
        this.nodeId = nodeId;
        this.prerelease = prerelease;
        this.publishedAt = publishedAt;
        this.tagName = tagName;
        this.tarballUrl = tarballUrl;
        this.targetCommitish = targetCommitish;
        this.uploadUrl = uploadUrl;
        this.url = url;
        this.zipballUrl = zipballUrl;
    }

    public List<Asset> getAssets() {
        return assets;
    }

    public String getAssetsUrl() {
        return assetsUrl;
    }

    public Author getAuthor() {
        return author;
    }

    public String getBody() {
        return body;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public boolean getDraft() {
        return draft;
    }

    public String getHtmlUrl() {
        return htmlUrl;
    }

    public int getId() {
        return id;
    }

    public int getMentionsCount() {
        return mentionsCount;
    }

    public String getName() {
        return name;
    }

    public String getNodeId() {
        return nodeId;
    }

    public boolean getPrerelease() {
        return prerelease;
    }

    public String getPublishedAt() {
        return publishedAt;
    }

    public String getTagName() {
        return tagName;
    }

    public String getTarballUrl() {
        return tarballUrl;
    }

    public String getTargetCommitish() {
        return targetCommitish;
    }

    public String getUploadUrl() {
        return uploadUrl;
    }

    public String getUrl() {
        return url;
    }

    public String getZipballUrl() {
        return zipballUrl;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        GithubReleaseInfo that = (GithubReleaseInfo) o;
        return draft == that.draft
                && id == that.id
                && mentionsCount == that.mentionsCount
                && prerelease == that.prerelease
                && Objects.equals(assets, that.assets)
                && Objects.equals(assetsUrl, that.assetsUrl)
                && Objects.equals(author, that.author)
                && Objects.equals(body, that.body)
                && Objects.equals(createdAt, that.createdAt)
                && Objects.equals(htmlUrl, that.htmlUrl)
                && Objects.equals(name, that.name)
                && Objects.equals(nodeId, that.nodeId)
                && Objects.equals(publishedAt, that.publishedAt)
                && Objects.equals(tagName, that.tagName)
                && Objects.equals(tarballUrl, that.tarballUrl)
                && Objects.equals(targetCommitish, that.targetCommitish)
                && Objects.equals(uploadUrl, that.uploadUrl)
                && Objects.equals(url, that.url)
                && Objects.equals(zipballUrl, that.zipballUrl);
    }

    @Override
    public int hashCode() {
        int result = assets != null ? assets.hashCode() : 0;
        result = 31 * result + (assetsUrl != null ? assetsUrl.hashCode() : 0);
        result = 31 * result + (author != null ? author.hashCode() : 0);
        result = 31 * result + (body != null ? body.hashCode() : 0);
        result = 31 * result + (createdAt != null ? createdAt.hashCode() : 0);
        result = 31 * result + (draft ? 1 : 0);
        result = 31 * result + (htmlUrl != null ? htmlUrl.hashCode() : 0);
        result = 31 * result + id;
        result = 31 * result + mentionsCount;
        result = 31 * result + (name != null ? name.hashCode() : 0);
        result = 31 * result + (nodeId != null ? nodeId.hashCode() : 0);
        result = 31 * result + (prerelease ? 1 : 0);
        result = 31 * result + (publishedAt != null ? publishedAt.hashCode() : 0);
        result = 31 * result + (tagName != null ? tagName.hashCode() : 0);
        result = 31 * result + (tarballUrl != null ? tarballUrl.hashCode() : 0);
        result = 31 * result + (targetCommitish != null ? targetCommitish.hashCode() : 0);
        result = 31 * result + (uploadUrl != null ? uploadUrl.hashCode() : 0);
        result = 31 * result + (url != null ? url.hashCode() : 0);
        result = 31 * result + (zipballUrl != null ? zipballUrl.hashCode() : 0);
        return result;
    }

    @Override
    public String toString() {
        return "GithubReleaseInfo(assets=" + assets
                + ", assetsUrl=" + assetsUrl
                + ", author=" + author
                + ", body=" + body
                + ", createdAt=" + createdAt
                + ", draft=" + draft
                + ", htmlUrl=" + htmlUrl
                + ", id=" + id
                + ", mentionsCount=" + mentionsCount
                + ", name=" + name
                + ", nodeId=" + nodeId
                + ", prerelease=" + prerelease
                + ", publishedAt=" + publishedAt
                + ", tagName=" + tagName
                + ", tarballUrl=" + tarballUrl
                + ", targetCommitish=" + targetCommitish
                + ", uploadUrl=" + uploadUrl
                + ", url=" + url
                + ", zipballUrl=" + zipballUrl
                + ")";
    }
}
