package org.autojs.autojs.ui.settings;

import android.content.Context;

import de.psdev.licensesdialog.LicenseResolver;
import de.psdev.licensesdialog.licenses.License;

import org.autojs.autoxjs.R;

/**
 * 由 Kotlin 文件 {@code LicenseInfo.kt} 转换而来。
 */
public final class LicenseInfo {

    public static final LicenseInfo INSTANCE = new LicenseInfo();

    private LicenseInfo() {
    }

    public void install() {
        LicenseResolver.registerLicense(new MozillaPublicLicense20());
    }
}

/**
 * 由 Kotlin 文件 {@code LicenseInfo.kt} 转换而来。
 */
class MozillaPublicLicense20 extends License {

    @Override
    public String getName() {
        return "Mozilla Public License 2.0";
    }

    @Override
    public String readSummaryTextFromResources(Context context) {
        return getContent(context, R.raw.mpl_20_summary);
    }

    @Override
    public String readFullTextFromResources(Context context) {
        return getContent(context, R.raw.mpl_20_full);
    }

    @Override
    public String getVersion() {
        return "2.0";
    }

    @Override
    public String getUrl() {
        return "https://www.mozilla.org/en-US/MPL/2.0/";
    }
}
