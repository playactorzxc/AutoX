package org.autojs.autojs.ui.shortcut;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.activity.result.contract.ActivityResultContract;

/**
 * 由 Kotlin 文件 {@code ShortcutIconSelectResult.kt} 转换而来。
 */
public class ShortcutIconSelectResult extends ActivityResultContract<Void, Uri> {

    @Override
    public Intent createIntent(Context context, Void input) {
        return new Intent(context, ShortcutIconSelectActivity_.class);
    }

    @Override
    public Uri parseResult(int resultCode, Intent intent) {
        return intent == null ? null : intent.getData();
    }
}
