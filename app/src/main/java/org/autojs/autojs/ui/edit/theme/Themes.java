package org.autojs.autojs.ui.edit.theme;

import android.annotation.SuppressLint;
import android.content.Context;

import com.stardust.pio.UncheckedIOException;

import io.reactivex.Observable;
import io.reactivex.schedulers.Schedulers;
import io.reactivex.subjects.PublishSubject;

import org.autojs.autojs.Pref;
import org.autojs.autojs.ui.util.NightMode;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Collections;
import java.util.List;

/**
 * Created by Stardust on 2018/2/22.
 * <p>
 * 由 Kotlin 文件 {@code Themes.kt} 转换而来。
 */
public final class Themes {

    public static final Themes INSTANCE = new Themes();

    private static final String ASSETS_THEMES_PATH = "editor/theme";
    private static final String DEFAULT_THEME = "Quiet Light";
    private static final String DARK_THEME = "Dark (Visual Studio)";

    private static List<Theme> sThemes = null;
    private static Theme sDefaultTheme = null;

    private Themes() {
    }

    @SuppressLint("CheckResult")
    public static Observable<List<Theme>> getAllThemes(Context context) {
        if (sThemes != null) {
            return Observable.just(sThemes);
        }
        PublishSubject<List<Theme>> subject = PublishSubject.create();
        INSTANCE.getAllThemesInner(context)
                .subscribeOn(Schedulers.io())
                .subscribe(themes -> {
                    if (themes != null) {
                        INSTANCE.setThemes(themes);
                        subject.onNext(sThemes);
                        subject.onComplete();
                    }
                }, obj -> obj.printStackTrace());
        return subject;
    }

    public Observable<Theme> getDefault(Context context) {
        if (sDefaultTheme != null) {
            return Observable.just(sDefaultTheme);
        }
        return getAllThemes(context).map(themes -> sDefaultTheme);
    }

    private synchronized void setThemes(List<Theme> themes) {
        if (sThemes != null) {
            return;
        }
        sThemes = Collections.unmodifiableList(themes);
        for (Theme theme : sThemes) {
            if (DEFAULT_THEME.equals(theme.getName())) {
                sDefaultTheme = theme;
                return;
            }
        }
        sDefaultTheme = sThemes.get(0);
    }

    private Observable<List<Theme>> getAllThemesInner(Context context) {
        if (sThemes != null) {
            return Observable.just(sThemes);
        }
        try {
            return Observable.fromArray(context.getAssets().list(ASSETS_THEMES_PATH))
                    .map(file -> context.getAssets().open(ASSETS_THEMES_PATH + "/" + file))
                    .map(stream -> Theme.fromJson(new InputStreamReader(stream)))
                    .toList()
                    .toObservable();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static Observable<Theme> getCurrent(Context context) {
        String currentTheme = (Pref.isNightModeEnabled() || NightMode.isSystemNightMode(context))
                ? DARK_THEME : Pref.getCurrentTheme();
        if (currentTheme == null) {
            return INSTANCE.getDefault(context);
        }
        final String themeName = currentTheme;
        return getAllThemes(context).map(themes -> {
            if (themes == null) {
                return null;
            }
            for (Theme theme : themes) {
                if (themeName.equals(theme.getName())) {
                    return theme;
                }
            }
            return themes.get(0);
        });
    }

    public static void setCurrent(String name) {
        Pref.setCurrentTheme(name);
    }
}
