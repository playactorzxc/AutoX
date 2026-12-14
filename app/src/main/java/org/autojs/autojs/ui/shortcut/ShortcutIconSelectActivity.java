package org.autojs.autojs.ui.shortcut;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.core.graphics.drawable.DrawableKt;
import androidx.core.net.UriKt;
import androidx.recyclerview.widget.RecyclerView;

import io.reactivex.Observable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;

import org.androidannotations.annotations.AfterViews;
import org.androidannotations.annotations.EActivity;
import org.androidannotations.annotations.ViewById;
import org.autojs.autoxjs.R;
import org.autojs.autojs.tool.BitmapTool;
import org.autojs.autojs.ui.BaseActivity;
import org.autojs.autojs.workground.WrapContentGridLayoutManger;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by Stardust on 2017/10/25.
 * Modified by wilinz on 2022/5/23
 * <p>
 * 由 Kotlin 文件 {@code ShortcutIconSelectActivity.kt} 转换而来。
 */
@EActivity(R.layout.activity_shortcut_icon_select)
public class ShortcutIconSelectActivity extends BaseActivity {

    public static final String EXTRA_PACKAGE_NAME = "extra_package_name";

    @ViewById(R.id.apps)
    public RecyclerView mApps;

    private PackageManager mPackageManager;
    private final List<AppItem> mAppList = new ArrayList<>();

    @AfterViews
    public void setupViews() {
        mPackageManager = getPackageManager();
        setToolbarAsBack(getString(R.string.text_select_icon));
        setupApps();
    }

    private void setupApps() {
        mApps.setAdapter(new AppsAdapter());
        WrapContentGridLayoutManger manager = new WrapContentGridLayoutManger(this, 5);
        manager.setDebugInfo("IconSelectView");
        mApps.setLayoutManager(manager);
        loadApps();
    }

    @SuppressLint("CheckResult")
    private void loadApps() {
        List<ApplicationInfo> packages = mPackageManager.getInstalledApplications(PackageManager.GET_META_DATA);
        Observable.fromIterable(packages)
                .observeOn(Schedulers.computation())
                .filter(appInfo -> appInfo.icon != 0)
                .map(info -> new AppItem(info))
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(icon -> {
                    mAppList.add(icon);
                    mApps.getAdapter().notifyItemInserted(mAppList.size() - 1);
                });
    }

    private void selectApp(AppItem appItem) {
        File file = new File(getCacheDir(), "icon/" + appItem.getInfo().packageName + ".png");
        File parentFile = file.getParentFile();
        if (parentFile != null && !parentFile.exists()) {
            parentFile.mkdirs();
        }
        Drawable icon = appItem.getIcon();
        Bitmap bitmap = DrawableKt.toBitmapOrNull(icon, icon.getIntrinsicWidth(),
                icon.getIntrinsicHeight(), null);
        if (bitmap != null) {
            BitmapTool.writeTo(bitmap, file);
        }
        setResult(
                RESULT_OK, new Intent().setData(UriKt.toUri(file))
        );
        finish();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_shortcut_icon_select, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        startActivityForResult(
                new Intent(Intent.ACTION_GET_CONTENT)
                        .setType("image/*"), 11234
        );
        return true;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK) {
            setResult(RESULT_OK, data);
            finish();
        }
    }

    /**
     * 由 Kotlin 文件 {@code ShortcutIconSelectActivity.kt} 转换而来。
     */
    private class AppItem {

        private ApplicationInfo info;
        private Drawable icon;

        AppItem(ApplicationInfo info) {
            this.info = info;
            this.icon = info.loadIcon(mPackageManager);
        }

        public ApplicationInfo getInfo() {
            return info;
        }

        public void setInfo(ApplicationInfo info) {
            this.info = info;
        }

        public Drawable getIcon() {
            return icon;
        }

        public void setIcon(Drawable icon) {
            this.icon = icon;
        }
    }

    /**
     * 由 Kotlin 文件 {@code ShortcutIconSelectActivity.kt} 转换而来。
     */
    private class AppIconViewHolder extends RecyclerView.ViewHolder {

        private ImageView icon;

        AppIconViewHolder(View itemView) {
            super(itemView);
            this.icon = (ImageView) itemView;
            this.icon.setOnClickListener(v -> selectApp(mAppList.get(getAdapterPosition())));
        }

        public ImageView getIcon() {
            return icon;
        }

        public void setIcon(ImageView icon) {
            this.icon = icon;
        }
    }

    /**
     * 由 Kotlin 文件 {@code ShortcutIconSelectActivity.kt} 转换而来。
     */
    private class AppsAdapter extends RecyclerView.Adapter<AppIconViewHolder> {

        @Override
        public AppIconViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            return new AppIconViewHolder(
                    LayoutInflater.from(parent.getContext())
                            .inflate(R.layout.app_icon_list_item, parent, false)
            );
        }

        @Override
        public void onBindViewHolder(AppIconViewHolder holder, int position) {
            holder.getIcon().setImageDrawable(mAppList.get(position).getIcon());
        }

        @Override
        public int getItemCount() {
            return mAppList.size();
        }
    }

    /**
     * @deprecated Use org/autojs/autojs/ui/shortcut/ShortcutIconSelectResult
     */
    @Deprecated
    public static Observable<Bitmap> getBitmapFromIntent(Context context, Intent data) {
        String packageName = data.getStringExtra(EXTRA_PACKAGE_NAME);
        if (packageName != null) {
            return Observable.fromCallable(() -> {
                Drawable drawable = context.getPackageManager().getApplicationIcon(packageName);
                return BitmapTool.drawableToBitmap(drawable);
            });
        }
        android.net.Uri uri = data.getData();
        if (uri == null) {
            return Observable.error(new IllegalArgumentException("invalid intent"));
        }
        return Observable.fromCallable(() ->
                BitmapFactory.decodeStream(
                        context.getContentResolver().openInputStream(
                                uri
                        )
                )
        );
    }

    /**
     * 由 Kotlin {@code companion object} 转换而来，保留 {@code ShortcutIconSelectActivity.Companion} 形态。
     */
    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static String getEXTRA_PACKAGE_NAME() {
            return EXTRA_PACKAGE_NAME;
        }

        /**
         * @deprecated Use org/autojs/autojs/ui/shortcut/ShortcutIconSelectResult
         */
        @Deprecated
        public static Observable<Bitmap> getBitmapFromIntent(Context context, Intent data) {
            return ShortcutIconSelectActivity.getBitmapFromIntent(context, data);
        }
    }

    public static final Companion Companion = new Companion();
}
