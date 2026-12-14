package org.autojs.autojs.ui.settings;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.util.Pair;
import androidx.fragment.app.DialogFragment;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.stardust.pio.PFiles;
import com.stardust.theme.app.ColorSelectActivity;
import com.stardust.theme.app.ColorSelectActivity.ColorItem;
import com.stardust.theme.util.ListBuilder;

import de.psdev.licensesdialog.LicensesDialog;

import org.autojs.autojs.ui.widget.CommonMarkdownView.DialogBuilder;
import org.autojs.autoxjs.R;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import kotlin.Unit;
import kotlin.jvm.functions.Function1;

/**
 * Created by Stardust on 2017/2/2.
 * update by aaron 2022年1月16日
 * <p>
 * 由 Kotlin 文件 {@code SettingsActivity.kt} 转换而来。
 */
public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        setUpUI();
    }

    private void setUpUI() {
        setUpToolbar();
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_setting, new PreferenceFragment()).commit();
    }

    private void setUpToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.text_setting);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    /**
     * 由 Kotlin 文件 {@code SettingsActivity.kt} 转换而来。
     */
    public static class PreferenceFragment extends PreferenceFragmentCompat {

        private final Map<String, Function1<Activity, Unit>> ACTION_MAP = new HashMap<>();

        @Override
        public void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            //.put(getString(R.string.text_theme_color), () -> selectThemeColor(getActivity()))
            // .put(getString(R.string.text_check_for_updates), () -> new UpdateCheckDialog(getActivity()).show())
            // .put(getString(R.string.text_issue_report), () -> startActivity(new Intent(getActivity(), IssueReporterActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)))
            ACTION_MAP.put(getString(R.string.text_about_me_and_repo), activity -> {
                activity.startActivity(
                        new Intent(activity, AboutActivity_.class)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                );
                return Unit.INSTANCE;
            });
            ACTION_MAP.put(getString(R.string.text_licenses), activity -> {
                showLicenseDialog(activity);
                return Unit.INSTANCE;
            });
            ACTION_MAP.put(getString(R.string.text_licenses_other), activity -> {
                showLicenseDialog2(activity);
                return Unit.INSTANCE;
            });
        }

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            addPreferencesFromResource(R.xml.preferences);
        }

        @Override
        public void onDisplayPreferenceDialog(Preference preference) {
            DialogFragment dialogFragment = null;
            if (preference instanceof ScriptDirPathPreference) {
                ScriptDirPathPreferenceFragmentCompat fragment =
                        ScriptDirPathPreferenceFragmentCompat.newInstance(preference.getKey());
                if (fragment != null) {
                    fragment.setTargetFragment(this, 1234);
                    fragment.show(
                            getParentFragmentManager(),
                            "androidx.preference.PreferenceFragment.DIALOG1"
                    );
                    return;
                }
            }
            super.onDisplayPreferenceDialog(preference);
        }

        @Override
        public boolean onPreferenceTreeClick(Preference preference) {
            Function1<Activity, Unit> action = ACTION_MAP.get(preference.getTitle().toString());
            Activity activity = requireActivity();
            if (action != null) {
                action.invoke(activity);
                return true;
            } else {
                return super.onPreferenceTreeClick(preference);
            }
        }

        private static void showLicenseDialog(Context context) {
            new LicensesDialog.Builder(context)
                    .setNotices(R.raw.licenses)
                    .setIncludeOwnLicense(true)
                    .build()
                    .show();
        }

        private static void showLicenseDialog2(Context context) {
            new DialogBuilder(context)
                    .padding(36, 0, 36, 0)
                    .markdown(PFiles.read(context.getResources().openRawResource(R.raw.licenses_other)))
                    .title(R.string.text_licenses_other)
                    .positiveText(R.string.ok)
                    .canceledOnTouchOutside(false)
                    .show();
        }

        /**
         * 由 Kotlin {@code companion object} 转换而来，保留 {@code PreferenceFragment.Companion} 形态。
         */
        public static final class Companion {

            public static final Companion Companion = new Companion();

            private Companion() {
            }
        }

        public static final Companion Companion = new Companion();
    }

    static {
        LicenseInfo.INSTANCE.install();
    }

    private static final List<Pair<Integer, Integer>> COLOR_ITEMS = new ListBuilder<Pair<Integer, Integer>>()
            .add(new Pair<>(R.color.theme_color_red, R.string.theme_color_red))
            .add(new Pair<>(R.color.theme_color_pink, R.string.theme_color_pink))
            .add(new Pair<>(R.color.theme_color_purple, R.string.theme_color_purple))
            .add(new Pair<>(R.color.theme_color_dark_purple, R.string.theme_color_dark_purple))
            .add(new Pair<>(R.color.theme_color_indigo, R.string.theme_color_indigo))
            .add(new Pair<>(R.color.theme_color_blue, R.string.theme_color_blue))
            .add(new Pair<>(R.color.theme_color_light_blue, R.string.theme_color_light_blue))
            .add(new Pair<>(R.color.theme_color_blue_green, R.string.theme_color_blue_green))
            .add(new Pair<>(R.color.theme_color_cyan, R.string.theme_color_cyan))
            .add(new Pair<>(R.color.theme_color_green, R.string.theme_color_green))
            .add(new Pair<>(R.color.theme_color_light_green, R.string.theme_color_light_green))
            .add(new Pair<>(R.color.theme_color_yellow_green, R.string.theme_color_yellow_green))
            .add(new Pair<>(R.color.theme_color_yellow, R.string.theme_color_yellow))
            .add(new Pair<>(R.color.theme_color_amber, R.string.theme_color_amber))
            .add(new Pair<>(R.color.theme_color_orange, R.string.theme_color_orange))
            .add(new Pair<>(R.color.theme_color_dark_orange, R.string.theme_color_dark_orange))
            .add(new Pair<>(R.color.theme_color_brown, R.string.theme_color_brown))
            .add(new Pair<>(R.color.theme_color_gray, R.string.theme_color_gray))
            .add(new Pair<>(R.color.theme_color_blue_gray, R.string.theme_color_blue_gray))
            .list();

    public static void selectThemeColor(Context context) {
        List<ColorItem> colorItems = new ArrayList<>(COLOR_ITEMS.size());
        for (Pair<Integer, Integer> item : COLOR_ITEMS) {
            colorItems.add(
                    new ColorItem(
                            context.getString(item.second),
                            context.getResources().getColor(item.first)
                    )
            );
        }
        ColorSelectActivity.startColorSelect(
                context,
                context.getString(R.string.mt_color_picker_title),
                colorItems
        );
    }

    /**
     * 由 Kotlin {@code companion object} 转换而来，保留 {@code SettingsActivity.Companion} 形态。
     */
    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static void selectThemeColor(Context context) {
            SettingsActivity.selectThemeColor(context);
        }
    }

    public static final Companion Companion = new Companion();
}
