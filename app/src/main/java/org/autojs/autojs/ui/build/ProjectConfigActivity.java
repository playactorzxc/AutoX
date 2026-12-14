package org.autojs.autojs.ui.build;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.lifecycle.LifecycleOwnerKt;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.material.textfield.TextInputLayout;
import com.stardust.autojs.project.ProjectConfig;
import com.stardust.pio.PFiles;

import io.reactivex.Observable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;

import kotlinx.coroutines.BuildersKt;
import kotlinx.coroutines.CoroutineStart;
import kotlin.Unit;
import kotlin.coroutines.EmptyCoroutineContext;

import org.androidannotations.annotations.AfterViews;
import org.androidannotations.annotations.Click;
import org.androidannotations.annotations.EActivity;
import org.androidannotations.annotations.ViewById;
import org.autojs.autojs.model.explorer.ExplorerDirPage;
import org.autojs.autojs.model.explorer.ExplorerFileItem;
import org.autojs.autojs.model.explorer.Explorers;
import org.autojs.autojs.model.project.ProjectTemplate;
import org.autojs.autojs.theme.dialog.ThemeColorMaterialDialogBuilder;
import org.autojs.autojs.tool.Random;
import org.autojs.autojs.ui.BaseActivity;
import org.autojs.autojs.ui.shortcut.ShortcutIconSelectActivity;
import org.autojs.autojs.ui.shortcut.ShortcutIconSelectActivity_;
import org.autojs.autojs.ui.widget.SimpleTextWatcher;
import org.autojs.autoxjs.R;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 由 Kotlin 文件 {@code ProjectConfigActivity.kt} 转换而来。
 */
@SuppressLint("NonConstantResourceId")
@EActivity(R.layout.activity_project_config)
public class ProjectConfigActivity extends BaseActivity {

    public static final String EXTRA_PARENT_DIRECTORY = "parent_directory";
    public static final String EXTRA_NEW_PROJECT = "new_project";
    public static final String EXTRA_DIRECTORY = "directory";
    private static final int REQUEST_CODE = 12477;
    private static final Pattern REGEX_PACKAGE_NAME =
            Pattern.compile("^([A-Za-z][A-Za-z\\d_]*\\.)+([A-Za-z][A-Za-z\\d_]*)$");

    @ViewById(R.id.project_location)
    public EditText mProjectLocation;

    @ViewById(R.id.app_name)
    public EditText mAppName;

    @ViewById(R.id.package_name)
    public EditText mPackageName;

    @ViewById(R.id.version_name)
    public EditText mVersionName;

    @ViewById(R.id.version_code)
    public EditText mVersionCode;

    @ViewById(R.id.main_file_name)
    public EditText mMainFileName;

    @ViewById(R.id.icon)
    public ImageView mIcon;

    private File mDirectory;
    private File mParentDirectory;
    private ProjectConfig mProjectConfig;
    private boolean mNewProject = false;
    private Bitmap mIconBitmap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mNewProject = getIntent().getBooleanExtra(EXTRA_NEW_PROJECT, false);
        String parentDirectory = getIntent().getStringExtra(EXTRA_PARENT_DIRECTORY);
        if (mNewProject) {
            if (parentDirectory == null) {
                finish();
                return;
            }
            mParentDirectory = new File(parentDirectory);
            mProjectConfig = new ProjectConfig();
        } else {
            String dir = getIntent().getStringExtra(EXTRA_DIRECTORY);
            if (dir == null) {
                finish();
                return;
            }
            mDirectory = new File(dir);
            BuildersKt.launch(LifecycleOwnerKt.getLifecycleScope(this),
                    EmptyCoroutineContext.INSTANCE, CoroutineStart.DEFAULT, (coroutineScope, cont) -> {
                        mProjectConfig = ProjectConfig.fromProject(mDirectory);
                        if (mProjectConfig == null) {
                            new ThemeColorMaterialDialogBuilder(ProjectConfigActivity.this)
                                    .title(R.string.text_invalid_project)
                                    .positiveText(R.string.ok)
                                    .dismissListener(dialog -> finish())
                                    .show();
                        }
                        return Unit.INSTANCE;
                    });
        }
    }

    /**
     * 由 Kotlin 成员扩展函数 {@code private fun String.replacePackageName(newValue: String): String} 转换而来，
     * 接收者作为第 1 个参数。
     */
    private String replacePackageName(String self, String newValue) {
        String[] parts = self.split("\\.");
        List<String> split = new ArrayList<>(Arrays.asList(parts));
        int lastIndex = split.size() - 1;
        if (lastIndex >= 0) {
            split.set(lastIndex, newValue);
        }
        String newPackage = String.join(".", split);
        return REGEX_PACKAGE_NAME.matcher(newPackage).matches() ? newPackage : self;
    }

    @AfterViews
    public void setupViews() {
        if (mProjectConfig == null) {
            return;
        }
        setToolbarAsBack(mNewProject ? getString(R.string.text_new_project) : mProjectConfig.getName());

        if (mNewProject) {
            setRandomPackageName();
            mAppName.addTextChangedListener(new SimpleTextWatcher(s -> {
                mProjectLocation.setText(
                        new File(mParentDirectory, s.toString()).getPath()
                );
                mPackageName.setText(
                        replacePackageName(mPackageName.getText().toString(), s.toString())
                );
            }));
        } else {
            mAppName.setText(mProjectConfig.getName());
            mVersionCode.setText(String.valueOf(mProjectConfig.getVersionCode()));
            mVersionName.setText(mProjectConfig.getVersionName());
            mMainFileName.setText(mProjectConfig.getMainScript());
            mProjectLocation.setVisibility(View.GONE);
            String packageName = mProjectConfig.getPackageName();
            if (packageName != null && !isBlank(packageName) && !REGEX_PACKAGE_NAME.matcher(packageName).matches()) {
                mPackageName.setText(packageName);
            } else {
                setRandomPackageName();
            }
            String icon = mProjectConfig.getIcon();
            if (icon != null) {
                Glide.with(this)
                        .setDefaultRequestOptions(
                                RequestOptions.skipMemoryCacheOf(true).diskCacheStrategy(
                                        DiskCacheStrategy.NONE
                                )
                        )
                        .load(new File(mDirectory, icon))
                        .into(mIcon);
            }
        }
    }

    private static boolean isBlank(String s) {
        if (s == null) {
            return true;
        }
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isWhitespace(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private void setRandomPackageName() {
        mPackageName.setText(
                getString(
                        R.string.format_default_package_name,
                        Random.getRandomString(6)
                )
        );
    }

    @SuppressLint("CheckResult")
    @Click(R.id.fab)
    public void commit() {
        if (!checkInputs()) {
            return;
        }
        syncProjectConfig();
        if (mIconBitmap != null) {
            saveIcon(mIconBitmap)
                    .subscribe(s -> saveProjectConfig(), e -> {
                        e.printStackTrace();
                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        } else {
            saveProjectConfig();
        }
    }

    @SuppressLint("CheckResult")
    private void saveProjectConfig() {
        BuildersKt.launch(LifecycleOwnerKt.getLifecycleScope(this),
                EmptyCoroutineContext.INSTANCE, CoroutineStart.DEFAULT, (coroutineScope, cont) -> {
                    try {
                        if (mNewProject) {
                            new ProjectTemplate(mProjectConfig, mDirectory).newProject();
                            Explorers.workspace()
                                    .notifyChildrenChanged(new ExplorerDirPage(mParentDirectory, null));
                        } else {
                            asyncWriteProjectConfig();
                            ExplorerFileItem item = new ExplorerFileItem(mDirectory, null);
                            Explorers.workspace().notifyItemChanged(item, item);
                        }
                        finish();
                    } catch (Exception e) {
                        e.printStackTrace();
                        Toast.makeText(ProjectConfigActivity.this, e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                    return Unit.INSTANCE;
                });
    }

    /**
     * 原 Kotlin 实现为 {@code private suspend fun asyncWriteProjectConfig() = withContext(Dispatchers.IO) { ... }}，
     * 按转换规约 §3-A 转换为同步方法（IO 调度器不再使用）。
     */
    private void asyncWriteProjectConfig() {
        PFiles.write(
                ProjectConfig.configFileOfDir(mDirectory.getPath()),
                mProjectConfig.toJson()
        );
    }

    @Click(R.id.icon)
    public void selectIcon() {
        ShortcutIconSelectActivity_.intent(this)
                .startForResult(REQUEST_CODE);
    }

    private void syncProjectConfig() {
        mProjectConfig.setName(mAppName.getText().toString());
        mProjectConfig.setVersionCode(Integer.parseInt(mVersionCode.getText().toString()));
        mProjectConfig.setVersionName(mVersionName.getText().toString());
        mProjectConfig.setMainScript(mMainFileName.getText().toString());
        mProjectConfig.setPackageName(mPackageName.getText().toString());
        if (mNewProject) {
            String location = mProjectLocation.getText().toString();
            mDirectory = new File(location);
        }
    }

    private boolean checkInputs() {
        boolean inputValid = true;
        inputValid = inputValid & checkNotEmpty(mAppName);
        inputValid = inputValid & checkNotEmpty(mVersionCode);
        inputValid = inputValid & checkNotEmpty(mVersionName);
        inputValid = inputValid & checkPackageNameValid(mPackageName);
        return inputValid;
    }

    private boolean checkPackageNameValid(EditText editText) {
        Editable text = editText.getText();
        String hint = ((TextInputLayout) editText.getParent().getParent()).getHint().toString();
        if (TextUtils.isEmpty(text)) {
            editText.setError(hint + getString(R.string.text_should_not_be_empty));
            return false;
        }
        if (!REGEX_PACKAGE_NAME.matcher(text).matches()) {
            editText.setError(getString(R.string.text_invalid_package_name));
            return false;
        }
        return true;
    }

    private boolean checkNotEmpty(EditText editText) {
        if (!TextUtils.isEmpty(editText.getText())) {
            return true;
        }
        // TODO: 2017/12/8 more beautiful ways?
        String hint = ((TextInputLayout) editText.getParent().getParent()).getHint().toString();
        editText.setError(hint + getString(R.string.text_should_not_be_empty));
        return false;
    }

    @SuppressLint("CheckResult")
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK) {
            return;
        }
        ShortcutIconSelectActivity.Companion.getBitmapFromIntent(getApplicationContext(), data)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(bitmap -> {
                    mIcon.setImageBitmap(bitmap);
                    mIconBitmap = bitmap;
                }, obj -> obj.printStackTrace());
    }

    @SuppressLint("CheckResult")
    private Observable<String> saveIcon(Bitmap b) {
        return Observable.just(b)
                .map(bitmap -> {
                    String iconPath = mProjectConfig.getIcon();
                    if (iconPath == null) {
                        iconPath = "res/logo.png";
                    }
                    File iconFile = new File(mDirectory, iconPath);
                    PFiles.ensureDir(iconFile.getPath());
                    try (FileOutputStream fos = new FileOutputStream(iconFile)) {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
                    }
                    return iconPath;
                })
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .doOnNext(iconPath -> mProjectConfig.setIcon(iconPath));
    }

    /**
     * 由 Kotlin {@code companion object} 转换而来，保留 {@code ProjectConfigActivity.Companion} 形态。
     */
    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static String getEXTRA_PARENT_DIRECTORY() {
            return EXTRA_PARENT_DIRECTORY;
        }

        public static String getEXTRA_NEW_PROJECT() {
            return EXTRA_NEW_PROJECT;
        }

        public static String getEXTRA_DIRECTORY() {
            return EXTRA_DIRECTORY;
        }
    }

    public static final Companion Companion = new Companion();
}
