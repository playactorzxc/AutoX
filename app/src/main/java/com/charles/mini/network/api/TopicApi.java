package com.charles.mini.network.api;

import com.charles.mini.network.entity.topic.Category;
import com.charles.mini.network.entity.topic.Topic;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

/**
 * 原 Kotlin 接口返回 {@code Deferred<T>}，按转换规约 §3-A 改为同步的 {@code Call<T>}。
 */
public interface TopicApi {

    @GET("/api/category/{cid}")
    Call<Category> getCategory(@Path("cid") long cid);

    @GET("/api/topic/{tid}")
    Call<Topic> getTopic(@Path("tid") long pid);


}
