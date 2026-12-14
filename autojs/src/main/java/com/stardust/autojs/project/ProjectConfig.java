package com.stardust.autojs.project;

import android.content.Context;

import androidx.annotation.Keep;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.stardust.pio.PFiles;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Modified by wilinz on 2022/5/23
 */
@Keep
public class ProjectConfig {

    public static final String CONFIG_FILE_NAME = "project.json";

    private static final Gson GSON = new GsonBuilder().serializeNulls().setPrettyPrinting().create();

    private String name;
    private String packageName;
    private int versionCode = 1;
    private String versionName = "1.0.0";
    private String icon;
    @SerializedName("main")
    private String mainScript;
    private Map<String, ScriptConfig> scripts = new HashMap<>();
    @SerializedName("build")
    private BuildInfo buildInfo = new BuildInfo();
    private LaunchConfig launchConfig = new LaunchConfig();
    @SerializedName("useFeatures")
    private ArrayList<String> features = new ArrayList<>();
    private String sourcePath;
    private String projectDirectory;
    private String outputPath;
    private String buildDir = "build";
    private List<String> ignoredDirs = Collections.emptyList();
    private List<String> libs = new ArrayList<>();
    private List<String> abis = new ArrayList<>(Constant.Abi.getAbis());
    private List<Asset> assets = Collections.emptyList();
    private SigningConfig signingConfig = new SigningConfig();
    @SerializedName("encrypt-code")
    private boolean isEncrypt = false;

    public ProjectConfig() {
    }

    public ProjectConfig(String name, String packageName, int versionCode, String versionName,
                         String icon, String mainScript, Map<String, ScriptConfig> scripts,
                         BuildInfo buildInfo, LaunchConfig launchConfig, ArrayList<String> features,
                         String sourcePath, String projectDirectory, String outputPath,
                         String buildDir, List<String> ignoredDirs, List<String> libs,
                         List<String> abis, List<Asset> assets, SigningConfig signingConfig,
                         boolean isEncrypt) {
        this.name = name;
        this.packageName = packageName;
        this.versionCode = versionCode;
        this.versionName = versionName;
        this.icon = icon;
        this.mainScript = mainScript;
        this.scripts = scripts;
        this.buildInfo = buildInfo;
        this.launchConfig = launchConfig;
        this.features = features;
        this.sourcePath = sourcePath;
        this.projectDirectory = projectDirectory;
        this.outputPath = outputPath;
        this.buildDir = buildDir;
        this.ignoredDirs = ignoredDirs;
        this.libs = libs;
        this.abis = abis;
        this.assets = assets;
        this.signingConfig = signingConfig;
        this.isEncrypt = isEncrypt;
    }

    /**
     * Kotlin data class {@code copy()} 的等价实现（全参浅拷贝）。
     * <p>
     * 供 Kotlin 侧 {@code projectConfig.copy()} 调用；Java 侧若需要局部拷贝也可直接用。
     */
    public ProjectConfig copy() {
        return new ProjectConfig(name, packageName, versionCode, versionName, icon, mainScript,
                scripts, buildInfo, launchConfig, features, sourcePath, projectDirectory, outputPath,
                buildDir, ignoredDirs, libs, abis, assets, signingConfig, isEncrypt);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    public int getVersionCode() {
        return versionCode;
    }

    public void setVersionCode(int versionCode) {
        this.versionCode = versionCode;
    }

    public String getVersionName() {
        return versionName;
    }

    public void setVersionName(String versionName) {
        this.versionName = versionName;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getMainScript() {
        return mainScript;
    }

    public void setMainScript(String mainScript) {
        this.mainScript = mainScript;
    }

    public Map<String, ScriptConfig> getScripts() {
        return scripts;
    }

    public void setScripts(Map<String, ScriptConfig> scripts) {
        this.scripts = scripts;
    }

    public BuildInfo getBuildInfo() {
        return buildInfo;
    }

    public void setBuildInfo(BuildInfo buildInfo) {
        this.buildInfo = buildInfo;
    }

    public LaunchConfig getLaunchConfig() {
        return launchConfig;
    }

    public void setLaunchConfig(LaunchConfig launchConfig) {
        this.launchConfig = launchConfig;
    }

    public ArrayList<String> getFeatures() {
        return features;
    }

    public void setFeatures(ArrayList<String> features) {
        this.features = features;
    }

    public String getSourcePath() {
        return sourcePath;
    }

    public void setSourcePath(String sourcePath) {
        this.sourcePath = sourcePath;
    }

    public String getProjectDirectory() {
        return projectDirectory;
    }

    public void setProjectDirectory(String projectDirectory) {
        this.projectDirectory = projectDirectory;
    }

    public String getOutputPath() {
        return outputPath;
    }

    public void setOutputPath(String outputPath) {
        this.outputPath = outputPath;
    }

    public String getBuildDir() {
        return buildDir;
    }

    public List<String> getIgnoredDirs() {
        return ignoredDirs;
    }

    public void setIgnoredDirs(List<String> ignoredDirs) {
        this.ignoredDirs = ignoredDirs;
    }

    public List<String> getLibs() {
        return libs;
    }

    public void setLibs(List<String> libs) {
        this.libs = libs;
    }

    public List<String> getAbis() {
        return abis;
    }

    public void setAbis(List<String> abis) {
        this.abis = abis;
    }

    public List<Asset> getAssets() {
        return assets;
    }

    public void setAssets(List<Asset> assets) {
        this.assets = assets;
    }

    public SigningConfig getSigningConfig() {
        return signingConfig;
    }

    public void setSigningConfig(SigningConfig signingConfig) {
        this.signingConfig = signingConfig;
    }

    public boolean isEncrypt() {
        return isEncrypt;
    }

    public void setEncrypt(boolean encrypt) {
        isEncrypt = encrypt;
    }

    public String getAbsolutePath(String name) {
        return name.startsWith("/") ? name : new File(this.projectDirectory, name).getAbsolutePath();
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ProjectConfig that = (ProjectConfig) o;
        return versionCode == that.versionCode
                && isEncrypt == that.isEncrypt
                && Objects.equals(name, that.name)
                && Objects.equals(packageName, that.packageName)
                && Objects.equals(versionName, that.versionName)
                && Objects.equals(icon, that.icon)
                && Objects.equals(mainScript, that.mainScript)
                && Objects.equals(scripts, that.scripts)
                && Objects.equals(buildInfo, that.buildInfo)
                && Objects.equals(launchConfig, that.launchConfig)
                && Objects.equals(features, that.features)
                && Objects.equals(sourcePath, that.sourcePath)
                && Objects.equals(projectDirectory, that.projectDirectory)
                && Objects.equals(outputPath, that.outputPath)
                && Objects.equals(buildDir, that.buildDir)
                && Objects.equals(ignoredDirs, that.ignoredDirs)
                && Objects.equals(libs, that.libs)
                && Objects.equals(abis, that.abis)
                && Objects.equals(assets, that.assets)
                && Objects.equals(signingConfig, that.signingConfig);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, packageName, versionCode, versionName, icon, mainScript, scripts,
                buildInfo, launchConfig, features, sourcePath, projectDirectory, outputPath, buildDir,
                ignoredDirs, libs, abis, assets, signingConfig, isEncrypt);
    }

    @Override
    public String toString() {
        return "ProjectConfig(name=" + name
                + ", packageName=" + packageName
                + ", versionCode=" + versionCode
                + ", versionName=" + versionName
                + ", icon=" + icon
                + ", mainScript=" + mainScript
                + ", scripts=" + scripts
                + ", buildInfo=" + buildInfo
                + ", launchConfig=" + launchConfig
                + ", features=" + features
                + ", sourcePath=" + sourcePath
                + ", projectDirectory=" + projectDirectory
                + ", outputPath=" + outputPath
                + ", buildDir=" + buildDir
                + ", ignoredDirs=" + ignoredDirs
                + ", libs=" + libs
                + ", abis=" + abis
                + ", assets=" + assets
                + ", signingConfig=" + signingConfig
                + ", isEncrypt=" + isEncrypt + ")";
    }

    public static ProjectConfig fromJson(String json) {
        ProjectConfig config = GSON.fromJson(json, ProjectConfig.class);
        return !isValid(config) ? null : config;
    }

    private static boolean isValid(ProjectConfig config) {
        return !isNullOrBlank(config.getName())
                && !isNullOrEmpty(config.getPackageName())
                && !isNullOrEmpty(config.getVersionName())
                && !isNullOrEmpty(config.getMainScript())
                && config.getVersionCode() != -1;
    }

    public static ProjectConfig fromAssets(Context context, String path) {
        try (InputStream is = context.getAssets().open(path)) {
            return fromJson(readAll(is));
        } catch (Exception e) {
            return null;
        }
    }

    public static ProjectConfig fromProject(File path) {
        File file;
        if (path.isFile()) {
            file = path;
        } else if (path.isDirectory()) {
            file = new File(path, CONFIG_FILE_NAME);
        } else {
            file = null;
        }
        try {
            return file != null ? fromJson(PFiles.read(file)) : null;
        } catch (Exception e) {
            return null;
        }
    }

    public static String configFileOfDir(String projectDir, String configName) {
        return PFiles.join(projectDir, configName);
    }

    public static String configFileOfDir(String projectDir) {
        return configFileOfDir(projectDir, CONFIG_FILE_NAME);
    }

    private static String readAll(InputStream is) {
        StringBuilder builder = new StringBuilder();
        char[] buffer = new char[4096];
        try (InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
            int n;
            while ((n = reader.read(buffer)) != -1) {
                builder.append(buffer, 0, n);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return builder.toString();
    }

    private static boolean isNullOrEmpty(String s) {
        return s == null || s.isEmpty();
    }

    private static boolean isNullOrBlank(String s) {
        if (s == null) return true;
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isWhitespace(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static String getCONFIG_FILE_NAME() {
            return CONFIG_FILE_NAME;
        }

        public static ProjectConfig fromJson(String json) {
            return ProjectConfig.fromJson(json);
        }

        public static ProjectConfig fromAssets(Context context, String path) {
            return ProjectConfig.fromAssets(context, path);
        }

        public static ProjectConfig fromProject(File path) {
            return ProjectConfig.fromProject(path);
        }

        public static String configFileOfDir(String projectDir, String configName) {
            return ProjectConfig.configFileOfDir(projectDir, configName);
        }

        public static String configFileOfDir(String projectDir) {
            return ProjectConfig.configFileOfDir(projectDir);
        }
    }
}
