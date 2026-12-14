package com.stardust.auojs.inrt;

import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import org.autojs.autoxjs.inrt.R;

/**
 * Created by Stardust on 2017/12/8.
 * <p>
 * 由 Kotlin {@code class SettingsActivity : AppCompatActivity()} 转换而来，
 * 内部的 {@code class PreferenceFragment} 为嵌套类，Java 中为 {@code static} 嵌套类。
 */
public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setupViews();
    }

    private void setupViews() {
        setContentView(R.layout.activity_settings);
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_setting, new PreferenceFragment())
                .commit();
        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.text_settings);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    public static class PreferenceFragment extends PreferenceFragmentCompat {

        @Override
        public void onCreate(@Nullable Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);

        }

        @Override
        public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
            addPreferencesFromResource(R.xml.preference);
        }

        @Override
        public boolean onPreferenceTreeClick(Preference preference) {
           /* preference.setOnPreferenceClickListener {
                when (preference.key) {
                    getString(R.string.key_enable_floating_window) -> {
                        with(FloatingWindowPermissions) {
                            if (!isCanDrawOverlays(this@PreferenceFragment.requireContext())) {
                                getCanDrawOverlaysIntent()?.let { startActivity(it) }
                                return@setOnPreferenceClickListener false
                            }
                            return@setOnPreferenceClickListener true
                        }
                    }
                }
            }*/

            Log.d("inrt", "onPreferenceTreeClick: ");
            Log.d("inrt", "onPreferenceTreeClick: " + Pref.shouldEnableFloatingWindow());
            return super.onPreferenceTreeClick(preference);
        }

    }

}
