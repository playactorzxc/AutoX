package org.autojs.autojs.network.entity;

import com.google.gson.annotations.SerializedName;

import java.util.Objects;

public class Author {

    @SerializedName("avatar_url")
    private final String avatarUrl;
    @SerializedName("events_url")
    private final String eventsUrl;
    @SerializedName("followers_url")
    private final String followersUrl;
    @SerializedName("following_url")
    private final String followingUrl;
    @SerializedName("gists_url")
    private final String gistsUrl;
    @SerializedName("gravatar_id")
    private final String gravatarId;
    @SerializedName("html_url")
    private final String htmlUrl;
    @SerializedName("id")
    private final int id;
    @SerializedName("login")
    private final String login;
    @SerializedName("node_id")
    private final String nodeId;
    @SerializedName("organizations_url")
    private final String organizationsUrl;
    @SerializedName("received_events_url")
    private final String receivedEventsUrl;
    @SerializedName("repos_url")
    private final String reposUrl;
    @SerializedName("site_admin")
    private final boolean siteAdmin;
    @SerializedName("starred_url")
    private final String starredUrl;
    @SerializedName("subscriptions_url")
    private final String subscriptionsUrl;
    @SerializedName("type")
    private final String type;
    @SerializedName("url")
    private final String url;

    public Author(String avatarUrl, String eventsUrl, String followersUrl, String followingUrl,
                  String gistsUrl, String gravatarId, String htmlUrl, int id, String login,
                  String nodeId, String organizationsUrl, String receivedEventsUrl,
                  String reposUrl, boolean siteAdmin, String starredUrl, String subscriptionsUrl,
                  String type, String url) {
        this.avatarUrl = avatarUrl;
        this.eventsUrl = eventsUrl;
        this.followersUrl = followersUrl;
        this.followingUrl = followingUrl;
        this.gistsUrl = gistsUrl;
        this.gravatarId = gravatarId;
        this.htmlUrl = htmlUrl;
        this.id = id;
        this.login = login;
        this.nodeId = nodeId;
        this.organizationsUrl = organizationsUrl;
        this.receivedEventsUrl = receivedEventsUrl;
        this.reposUrl = reposUrl;
        this.siteAdmin = siteAdmin;
        this.starredUrl = starredUrl;
        this.subscriptionsUrl = subscriptionsUrl;
        this.type = type;
        this.url = url;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public String getEventsUrl() {
        return eventsUrl;
    }

    public String getFollowersUrl() {
        return followersUrl;
    }

    public String getFollowingUrl() {
        return followingUrl;
    }

    public String getGistsUrl() {
        return gistsUrl;
    }

    public String getGravatarId() {
        return gravatarId;
    }

    public String getHtmlUrl() {
        return htmlUrl;
    }

    public int getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public String getNodeId() {
        return nodeId;
    }

    public String getOrganizationsUrl() {
        return organizationsUrl;
    }

    public String getReceivedEventsUrl() {
        return receivedEventsUrl;
    }

    public String getReposUrl() {
        return reposUrl;
    }

    public boolean getSiteAdmin() {
        return siteAdmin;
    }

    public String getStarredUrl() {
        return starredUrl;
    }

    public String getSubscriptionsUrl() {
        return subscriptionsUrl;
    }

    public String getType() {
        return type;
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
        Author author = (Author) o;
        return id == author.id
                && siteAdmin == author.siteAdmin
                && Objects.equals(avatarUrl, author.avatarUrl)
                && Objects.equals(eventsUrl, author.eventsUrl)
                && Objects.equals(followersUrl, author.followersUrl)
                && Objects.equals(followingUrl, author.followingUrl)
                && Objects.equals(gistsUrl, author.gistsUrl)
                && Objects.equals(gravatarId, author.gravatarId)
                && Objects.equals(htmlUrl, author.htmlUrl)
                && Objects.equals(login, author.login)
                && Objects.equals(nodeId, author.nodeId)
                && Objects.equals(organizationsUrl, author.organizationsUrl)
                && Objects.equals(receivedEventsUrl, author.receivedEventsUrl)
                && Objects.equals(reposUrl, author.reposUrl)
                && Objects.equals(starredUrl, author.starredUrl)
                && Objects.equals(subscriptionsUrl, author.subscriptionsUrl)
                && Objects.equals(type, author.type)
                && Objects.equals(url, author.url);
    }

    @Override
    public int hashCode() {
        int result = avatarUrl != null ? avatarUrl.hashCode() : 0;
        result = 31 * result + (eventsUrl != null ? eventsUrl.hashCode() : 0);
        result = 31 * result + (followersUrl != null ? followersUrl.hashCode() : 0);
        result = 31 * result + (followingUrl != null ? followingUrl.hashCode() : 0);
        result = 31 * result + (gistsUrl != null ? gistsUrl.hashCode() : 0);
        result = 31 * result + (gravatarId != null ? gravatarId.hashCode() : 0);
        result = 31 * result + (htmlUrl != null ? htmlUrl.hashCode() : 0);
        result = 31 * result + id;
        result = 31 * result + (login != null ? login.hashCode() : 0);
        result = 31 * result + (nodeId != null ? nodeId.hashCode() : 0);
        result = 31 * result + (organizationsUrl != null ? organizationsUrl.hashCode() : 0);
        result = 31 * result + (receivedEventsUrl != null ? receivedEventsUrl.hashCode() : 0);
        result = 31 * result + (reposUrl != null ? reposUrl.hashCode() : 0);
        result = 31 * result + (siteAdmin ? 1 : 0);
        result = 31 * result + (starredUrl != null ? starredUrl.hashCode() : 0);
        result = 31 * result + (subscriptionsUrl != null ? subscriptionsUrl.hashCode() : 0);
        result = 31 * result + (type != null ? type.hashCode() : 0);
        result = 31 * result + (url != null ? url.hashCode() : 0);
        return result;
    }

    @Override
    public String toString() {
        return "Author(avatarUrl=" + avatarUrl
                + ", eventsUrl=" + eventsUrl
                + ", followersUrl=" + followersUrl
                + ", followingUrl=" + followingUrl
                + ", gistsUrl=" + gistsUrl
                + ", gravatarId=" + gravatarId
                + ", htmlUrl=" + htmlUrl
                + ", id=" + id
                + ", login=" + login
                + ", nodeId=" + nodeId
                + ", organizationsUrl=" + organizationsUrl
                + ", receivedEventsUrl=" + receivedEventsUrl
                + ", reposUrl=" + reposUrl
                + ", siteAdmin=" + siteAdmin
                + ", starredUrl=" + starredUrl
                + ", subscriptionsUrl=" + subscriptionsUrl
                + ", type=" + type
                + ", url=" + url
                + ")";
    }
}
