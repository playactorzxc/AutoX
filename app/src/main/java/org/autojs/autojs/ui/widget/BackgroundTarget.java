package org.autojs.autojs.ui.widget;

import android.graphics.drawable.Drawable;
import android.view.View;

import com.bumptech.glide.request.target.CustomViewTarget;
import com.bumptech.glide.request.transition.Transition;

/**
 * 由 Kotlin 文件 {@code BackgroundTarget.kt} 转换而来。
 */
public class BackgroundTarget extends CustomViewTarget<View, Drawable> {

    public BackgroundTarget(View view) {
        super(view);
    }

    @Override
    public void onLoadFailed(Drawable errorDrawable) {
        if (errorDrawable != null) {
            getView().setBackground(errorDrawable);
        }
    }

    @Override
    public void onResourceCleared(Drawable placeholder) {
        if (placeholder != null) {
            getView().setBackground(placeholder);
        }
    }

    @Override
    public void onResourceReady(Drawable resource, Transition<? super Drawable> transition) {
        getView().setBackground(resource);
    }
}
