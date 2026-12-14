package org.autojs.autojs.network.api;

import org.autojs.autojs.network.entity.GithubReleaseInfo;
import org.autojs.autojs.network.entity.GithubReleaseInfoList;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.Path;

/**
 * 原 Kotlin 挂起接口函数按转换规约 §3-A 改为同步方法。
 * <p>
 * 注意：Retrofit 2.9.0 不支持直接返回 POJO 的同步方法（只能返回 {@code Call<T>}），
 * 因此这里返回 {@code Call<T>}，由调用方通过 {@code execute()} 同步获取结果。
 */
public interface GithubUpdateCheckApi {
    @GET("/repos/kkevsekk1/AutoX/releases/latest")
    @Headers("Cache-Control: no-cache")
    Call<GithubReleaseInfo> getGithubLastReleaseInfo();

    @GET("/repos/kkevsekk1/AutoX/releases/tags/{tag}")
    @Headers("Cache-Control: no-cache")
    Call<GithubReleaseInfo> getGithubLastReleaseInfo(@Path("tag") String tag);

    @GET("/repos/kkevsekk1/AutoX/releases")
    @Headers("Cache-Control: no-cache")
    Call<GithubReleaseInfoList> getGithubReleaseInfoList();
}
