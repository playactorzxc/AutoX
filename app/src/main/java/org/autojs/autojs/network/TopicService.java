package org.autojs.autojs.network;

import org.autojs.autojs.network.api.TopicApi;
import org.autojs.autojs.network.entity.topic.Category;
import org.autojs.autojs.network.entity.topic.Post;
import org.autojs.autojs.network.entity.topic.Topic;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

import retrofit2.Call;
import retrofit2.Response;

/**
 * 原 Kotlin 挂起函数全部按转换规约 §3-A 改为同步方法。
 */
public final class TopicService {

    private static final long CID_SCRIPTS = 9L;

    private static final TopicApi mTopicApi = NodeBB.instance.getRetrofit().create(TopicApi.class);

    public static final TopicService INSTANCE = new TopicService();

    private TopicService() {
    }

    public List<Topic> getTopics(long cid) throws IOException {
        Category category = execute(mTopicApi.getCategory(cid));
        List<Topic> topics = category.getTopics();
        List<Topic> result = new ArrayList<>();
        for (Topic topic : topics) {
            if (topic.getAppInfo() != null) {
                result.add(topic);
            }
        }
        return result;
    }

    public Post getMainPost(Topic topic) throws IOException {
        Topic fullTopic = execute(mTopicApi.getTopic(Long.parseLong(topic.getTid())));
        List<Post> posts = fullTopic.getPosts();
        for (Post post : posts) {
            if (Objects.equals(post.getPid(), topic.getMainPid())) {
                topic.setMainPost(post);
                return topic.getMainPost();
            }
        }
        throw new NoSuchElementException("Collection contains no element matching the predicate.");
    }

    public List<Topic> getScriptsTopics() throws IOException {
        return getTopics(CID_SCRIPTS);
    }

    /**
     * 等价于 Kotlin 的 {@code Deferred.await()}：非 2xx 响应抛出 {@link retrofit2.HttpException}。
     */
    private static <T> T execute(Call<T> call) throws IOException {
        Response<T> response = call.execute();
        if (!response.isSuccessful()) {
            throw new retrofit2.HttpException(response);
        }
        return response.body();
    }
}
