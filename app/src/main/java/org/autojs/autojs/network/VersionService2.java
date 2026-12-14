package org.autojs.autojs.network;

import org.autojs.autojs.network.api.GithubUpdateCheckApi;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class VersionService2 {

    public static final VersionService2 INSTANCE = new VersionService2();

    private final Retrofit retrofit = new Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build();

    private final GithubUpdateCheckApi gitUpdateCheckApi = retrofit.create(GithubUpdateCheckApi.class);

    private VersionService2() {
    }

    public GithubUpdateCheckApi getGitUpdateCheckApi() {
        return gitUpdateCheckApi;
    }
}
