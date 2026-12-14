package org.autojs.autojs.build;

import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.util.Log;

import com.stardust.app.GlobalAppContext;
import com.stardust.autojs.apkbuilder.ApkPackager;
import com.stardust.autojs.apkbuilder.ManifestEditor;
import com.stardust.autojs.project.Asset;
import com.stardust.autojs.project.BuildInfo;
import com.stardust.autojs.project.Constant;
import com.stardust.autojs.project.LaunchConfig;
import com.stardust.autojs.project.ProjectConfig;
import com.stardust.autojs.script.EncryptedScriptFileHeader;
import com.stardust.autojs.script.JavaScriptFileSource;
import com.stardust.pio.PFiles;
import com.stardust.util.AdvancedEncryptionStandard;
import com.stardust.util.MD5;

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.autojs.autojs.tool.UriTool;
import org.autojs.autojs.tool.ZipTool;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import kotlin.Unit;
import kotlin.jvm.functions.Function2;

import kotlinx.coroutines.channels.BufferOverflow;
import kotlinx.coroutines.flow.MutableSharedFlow;
import kotlinx.coroutines.flow.SharedFlow;
import kotlinx.coroutines.flow.SharedFlowKt;

import pxb.android.StringItem;
import pxb.android.axml.AxmlWriter;
import zhao.arsceditor.ArscUtil;
import zhao.arsceditor.ResDecoder.ARSCDecoder;

/**
 * Created by Stardust on 2017/10/24.
 * Modified by wilinz on 2022/5/23
 * <p>
 * 由 Kotlin {@code class ApkBuilder(apkInputStream, outApkFile, workspacePath)} 转换而来。
 * <p>
 * <b>行为等价性说明</b>：原 Kotlin 的 {@code prepare/finish/build/sign/cleanWorkspace} 是
 * {@code suspend} 函数，其中唯一的挂起点是 {@code MutableSharedFlow.emit(...)}。
 * Java 侧无法直接调用挂起函数，这里改用非挂起的 {@code tryEmit(...)}，
 * 因此这些方法在 Java 侧变成普通同步方法（详见交付报告）。
 */
public class ApkBuilder {

    /**
     * 原 Kotlin {@code object BuildState}。
     */
    public static final class BuildState {

        public static final BuildState INSTANCE = new BuildState();

        public static final int PREPARE = 0;

        public static final int BUILD = 1;

        public static final int SIGN = 2;

        public static final int CLEAN = 3;

        public static final int FINISH = 4;

        private BuildState() {
        }
    }

    private static final String NO_SIGN_APK_SUFFIX = "_no-sign.apk";

    private static final Pattern stripPattern = Pattern.compile("^META-INF/(.*)[.](SF|RSA|DSA|MF)$");

    private static final String TAG = "ApkBuilder";

    private final File outApkFile;

    private final String workspacePath;

    private final ApkPackager apkPackager;

    private final String waitSignApk1;

    private final String nativePath;

    private MutableSharedFlow<Integer> _progressState =
            SharedFlowKt.MutableSharedFlow(0, 0, BufferOverflow.SUSPEND);

    private String arscPackageName = null;

    private ManifestEditor manifestEditor = null;

    private ProjectConfig projectConfig = null;

    private String encryptInitVector = null;

    private String encryptKey = null;

    private int splashThemeId = 0;

    private int noDisplayThemeId = 0;

    public ApkBuilder(InputStream apkInputStream, File outApkFile, String workspacePath) {
        this.outApkFile = outApkFile;
        this.workspacePath = workspacePath;
        this.apkPackager = new ApkPackager(apkInputStream, workspacePath);
        String parent = outApkFile.getParent();
        if (parent == null) {
            throw new NullPointerException();
        }
        this.waitSignApk1 = PFiles.join(parent, PFiles.getNameWithoutExtension(outApkFile.getPath()) + NO_SIGN_APK_SUFFIX);
        this.nativePath = new File(GlobalAppContext.get().getCacheDir(), "native-lib").getPath();
        PFiles.ensureDir(outApkFile.getPath());
    }

    public SharedFlow<Integer> getProgressState() {
        // kotlinx.coroutines 的 asSharedFlow() 在 Java 侧不可访问（内部 facade），
        // MutableSharedFlow 本身即实现了 SharedFlow，此处直接返回，行为等价。
        return _progressState;
    }

    /**
     * 新建工作目录并解压apk
     */
    public ApkBuilder prepare() throws IOException, PackageManager.NameNotFoundException {
        _progressState.tryEmit(BuildState.PREPARE);
        new File(workspacePath).mkdirs();
        apkPackager.unzip();
        unzipLibs();
        return this;
    }

    public void finish() {
        _progressState.tryEmit(BuildState.FINISH);
    }

    private void unzipLibs() throws IOException, PackageManager.NameNotFoundException {
        Context context = GlobalAppContext.get();
        File myApkFile =
                new File(context.getPackageManager().getApplicationInfo(context.getPackageName(), 0).sourceDir);
        ZipTool.unzip(myApkFile, new File(nativePath), "lib/");
    }

    private ApkBuilder setScriptFile(String path) throws Exception {
        if (PFiles.isDir(path)) {
            copyDir(path, "assets/project/");
        } else {
            replaceFile(new File(path), "assets/project/" + projectConfig.getMainScript());
        }
        return this;
    }

    private String getAbsolutePath(String name) {
        return projectConfig.getAbsolutePath(name);
    }

    public void copyDir(String srcPath, String relativeTargetPath, List<String> ignoredPathList) throws Exception {
        List<String> ignoredPath1 = new ArrayList<>(ignoredPathList);
        List<String> ignoredDirs = new ArrayList<>();
        for (String ignoredDir : projectConfig.getIgnoredDirs()) {
            ignoredDirs.add(getAbsolutePath(ignoredDir));
        }
        org.autojs.autojs.tool.List.addAllIfNotExist(ignoredPath1, ignoredDirs);

        File fromDir = new File(srcPath);
        File toDir = new File(workspacePath, relativeTargetPath);
        toDir.mkdirs();

        File[] listed = fromDir.listFiles();
        if (listed == null) {
            return;
        }
        List<File> children = new ArrayList<>();
        for (File file : listed) {
            boolean ignored = false;
            for (String ignoredPath : ignoredPath1) {
                String dir = ignoredPath.endsWith("/") ? ignoredPath : ignoredPath + "/";
                if (file.getPath().startsWith(dir)
                        || file.getCanonicalFile().equals(new File(ignoredPath).getCanonicalFile())) {
                    ignored = true;
                    break;
                }
            }
            if (!ignored) {
                children.add(file);
            }
        }

        for (File child : children) {
            if (child.isFile()) {
                if (child.getName().endsWith(".js")) {
                    encryptToDir(child, toDir);
                } else {
                    copyFile(child, new File(toDir, child.getName()), true);
                }
            } else {
                copyDir(child.getPath(), PFiles.join(relativeTargetPath, child.getName() + "/"));
            }
        }
    }

    /**
     * 原 Kotlin 默认参数 {@code ignoredPathList: List<String> = emptyList()} 的重载。
     */
    public void copyDir(String srcPath, String relativeTargetPath) throws Exception {
        copyDir(srcPath, relativeTargetPath, Collections.emptyList());
    }

    private void encryptToDir(File file, File toDir) throws Exception {
        File newFile = new File(toDir, file.getName());
        encrypt(file, newFile);
    }

    private void encrypt(File file, File newFile) throws Exception {
        if (!projectConfig.isEncrypt()) {
            newFile.delete();
            copyFile(file, newFile, false);
            return;
        }
        OutputStream out = new FileOutputStream(newFile);
        EncryptedScriptFileHeader.INSTANCE.writeHeader(
                out,
                (short) new JavaScriptFileSource(file).getExecutionMode()
        );
        new AdvancedEncryptionStandard(
                encryptKey.getBytes(),
                encryptInitVector
        ).encrypt(new FileInputStream(file), out, true);
    }

    public ApkBuilder replaceFile(File oldFile, String relativeTargetPath) throws Exception {
        File newFile = new File(workspacePath, relativeTargetPath);
        if (newFile.getName().endsWith(".js")) {
            encrypt(oldFile, newFile);
        } else {
            copyFile(oldFile, newFile, true);
        }
        return this;
    }

    public ApkBuilder withConfig(ProjectConfig config) throws Exception {
        projectConfig = config;
        if (!config.getLaunchConfig().getDisplaySplash()) {
            //在这里给splashThemeId赋值
            File arsc = new File(workspacePath, "resources.arsc");
            ArscUtil util = new ArscUtil();
            util.openArsc(arsc.getAbsolutePath(), (p1, type, key, value, id) -> {
                if ("style".equals(type)) {
                    if ("ScriptTheme.Splash".equals(key)) {
                        splashThemeId = id;
                    } else if ("SplashNoDisplay".equals(key)) {
                        noDisplayThemeId = id;
                    }
                }
                return Unit.INSTANCE;
            });
        }
        manifestEditor = editManifest()
                .setAppName(config.getName())
                .setVersionName(config.getVersionName())
                .setVersionCode(config.getVersionCode())
                .setPackageName(config.getPackageName());

        arscPackageName = config.getPackageName();
        updateAndWriteProjectConfig(config);
        copyLibraries(config);
        copyAssets(config);
        setScriptFile(config.getSourcePath());
        return this;
    }

    private void copyAssets(ProjectConfig config) throws Exception {
        for (Asset it : config.getAssets()) {
            String form = it.getForm();
            if (!form.matches("^.*?://.*|^/.*") || form.startsWith("./")) {
                form = getAbsolutePath(form);
            }
            File relativeTo = new File("assets", it.getTo());
            File to = new File(workspacePath, relativeTo.getPath());

            if (form.startsWith(Constant.Protocol.ASSETS)) {
                String path = form.replace(Constant.Protocol.ASSETS + "/", "");
                PFiles.copyAssetDir(GlobalAppContext.get().getAssets(), path, to.getPath(), null);
                continue;
            }

            if (it.getTo().equals(Constant.Assets.PROJECT)) {
                File file = new File(form);
                copyDir(
                        file.getPath(),
                        relativeTo.getPath(),
                        Arrays.asList(
                                getAbsolutePath(ProjectConfig.CONFIG_FILE_NAME),
                                getAbsolutePath(projectConfig.getSourcePath())
                        )
                );
                continue;
            }

            File file = new File(form);
            if (file.isFile()) {
                copyFile(file, to, true);
            } else {
                copyDir(
                        file.getPath(),
                        relativeTo.getPath()
                );
            }

        }
    }

    private void copyLibraries(ProjectConfig config) {
        org.autojs.autojs.tool.List.addAllIfNotExist(config.getLibs(), Constant.Libraries.getTERMINAL_EMULATOR());
        for (String abi : config.getAbis()) {
            for (String name : config.getLibs()) {
                try {
                    copyFile(
                            new File(nativePath, abi + "/" + name),
                            new File(workspacePath, "lib/" + abi + "/" + name),
                            true
                    );
                } catch (Throwable ignored) {
                    // 原 Kotlin 使用 kotlin.runCatching { ... }，异常被吞掉
                }
            }
        }
    }

    public ManifestEditor editManifest() throws FileNotFoundException {
        manifestEditor = new ManifestEditorWithAuthorities(new FileInputStream(getManifestFile()));
        return manifestEditor;
    }

    private File getManifestFile() {
        return new File(workspacePath, "AndroidManifest.xml");
    }

    private void updateAndWriteProjectConfig(ProjectConfig config) throws IOException {
        config.setBuildInfo(BuildInfo.generate(
                config.getVersionCode()
        ));
        File projectFile = new File(workspacePath, "assets/project/project.json");
        File parentFile = projectFile.getParentFile();
        if (parentFile != null && !parentFile.exists()) {
            parentFile.mkdirs();
        }
        Files.write(projectFile.toPath(), config.toJson().getBytes(StandardCharsets.UTF_8));
        encryptKey =
                MD5.md5(config.getPackageName() + config.getVersionName() + config.getMainScript());
        encryptInitVector =
                MD5.md5(config.getBuildInfo().getBuildId() + config.getName())
                        .substring(0, 16);
    }

    public ApkBuilder build() throws IOException {
        _progressState.tryEmit(BuildState.BUILD);
        if (manifestEditor != null) {
            manifestEditor.commit();
            manifestEditor.writeTo(new FileOutputStream(getManifestFile()));
        }
        String dir = projectConfig.getProjectDirectory();
        buildArsc(
                (key, path) -> {
                    String icon;
                    if (Constant.ResourceId.LAUNCHER_ICON.equals(key)) {
                        icon = projectConfig.getIcon();
                    } else if (Constant.ResourceId.SPLASH_ICON.equals(key)) {
                        icon = projectConfig.getLaunchConfig().getSplashIcon();
                    } else {
                        icon = null;
                    }
                    if (icon != null) {
                        Uri uri = UriTool.parseUriOrNull(icon);
                        if (uri == null) {
                            uri = Uri.fromFile(new File(dir, icon));
                        }
                        try {
                            UriTool.copyTo(uri, GlobalAppContext.get(), new File(workspacePath, path));
                        } catch (IOException e) {
                            // 原 Kotlin 中 copyTo 不声明受检异常，这里包装为运行时异常。
                            throw new RuntimeException(e);
                        }
                    }
                    return Unit.INSTANCE;
                }
        );
        return this;
    }

    public ApkBuilder sign(String keyStorePath, String keyPassword) throws Exception {
        _progressState.tryEmit(BuildState.SIGN);
        if (keyPassword != null && !keyPassword.isEmpty() && keyStorePath != null && !keyStorePath.isEmpty()) {
            File waitSignApk = new File(waitSignApk1);
            try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(waitSignApk))) {
                inZip(new File(workspacePath), zos);
            }
            ApkSigner.INSTANCE.sign(keyStorePath, keyPassword, waitSignApk, outApkFile);
        } else {
            try (FileOutputStream out = new FileOutputStream(outApkFile)) {
                DefaultSign.INSTANCE.sign(new File(workspacePath), out);
            }
        }
        return this;
    }

    public ApkBuilder cleanWorkspace() {
        _progressState.tryEmit(BuildState.CLEAN);
        delete(new File(workspacePath));
        delete(new File(nativePath));
        File waitSignApk = new File(waitSignApk1);
        if (waitSignApk.exists()) {
            delete(waitSignApk);
        }
        return this;
    }

    private void buildArsc(Function2<? super String, ? super String, Unit> onReplaceIcon) throws IOException {
        File oldArsc = new File(workspacePath, "resources.arsc");
        File newArsc = new File(workspacePath, "resources_new.arsc");
        ARSCDecoder decoder =
                new ARSCDecoder(new BufferedInputStream(new FileInputStream(oldArsc)), null, false);
        try (FileOutputStream out = new FileOutputStream(newArsc)) {
            //这里替换包名后会导致资源文件出错，因此还是用原包名"org.autojs.autoxjs.inrt"
            decoder.CloneArsc(out, "org.autojs.autoxjs.inrt", false);
        }
        ArscUtil util = new ArscUtil();
        util.openArsc(newArsc.getAbsolutePath(), (p1, type, key, value, id) -> {
            if ("mipmap".equals(type) || "drawable".equals(type)) {
                onReplaceIcon.invoke(key, value);
            }
            return Unit.INSTANCE;
        });
        // 收集字符资源，以准备根据key进行替换

        util.getResouces("string", "[DEFAULT]");
        LaunchConfig launchConfig = projectConfig.getLaunchConfig();
        util.changeResource("powered_by_autojs", launchConfig.getSplashText());
        if (!isBlank(launchConfig.getServiceDesc())) {
            util.changeResource(
                    "text_accessibility_service_description",
                    launchConfig.getServiceDesc()
            );
        }
        util.saveArsc(newArsc.getAbsolutePath(), oldArsc.getAbsolutePath());
        newArsc.delete();
    }

    private void delete(File file) {
        if (file.isFile()) {
            file.delete();
        } else {
            File[] files = file.listFiles();
            if (files == null) {
                return;
            }
            for (File child : files) {
                delete(child);
            }
            file.delete();
        }
    }

    // 重新压缩apk
    private void inZip(File dir, ZipOutputStream out) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        DigestOutputStream dos = new DigestOutputStream(out, md);
        delete(new File(dir.getPath() + "/META-INF/MANIFEST.MF"));
        delete(new File(dir.getPath() + "/META-INF/CERT.RSA"));
        delete(new File(dir.getPath() + "/META-INF/CERT.SF"));
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (file.isFile()) {
                doFile(file.getName(), file, out, dos);
            } else {
                doDir(file.getName() + "/", file, out, dos);
            }
        }
    }

    /**
     * 等价于 Kotlin 的 {@code File.copyTo(target, overwrite)}。
     */
    private static void copyFile(File source, File target, boolean overwrite) throws IOException {
        if (!overwrite && target.exists()) {
            throw new FileAlreadyExistsException("File " + target + " already exists.");
        }
        if (!source.exists()) {
            throw new FileNotFoundException("File " + source + " does not exist.");
        }
        try (InputStream in = new FileInputStream(source); OutputStream out = new FileOutputStream(target)) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
        }
    }

    /**
     * 等价于 Kotlin 的 {@code CharSequence.isBlank()}。
     */
    private static boolean isBlank(CharSequence s) {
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

    private class ManifestEditorWithAuthorities extends ManifestEditor {

        ManifestEditorWithAuthorities(InputStream manifestInputStream) {
            super(manifestInputStream);
        }

        @Override
        public void onAttr(AxmlWriter.Attr attr) {
            if (projectConfig.getLaunchConfig().isHideLauncher() && attr.value instanceof StringItem
                    && "android.intent.category.LAUNCHER".equals(((StringItem) attr.value).data)) {
                Log.e("attr", "onAttr: " + ((StringItem) attr.value).data + "----" + "");
                ((StringItem) attr.value).data = "android.intent.category.DEFAULT";
            } else if (projectConfig.getLaunchConfig().isHideAccessibilityServices()
                    && "permission".equals(attr.name.data) && attr.value instanceof StringItem
                    && "android.permission.BIND_ACCESSIBILITY_SERVICE".equals(((StringItem) attr.value).data)) {
                ((StringItem) attr.value).data = "";
            } else if (!projectConfig.getLaunchConfig().getDisplaySplash() && splashThemeId != 0
                    && Integer.valueOf(splashThemeId).equals(attr.value)) {
                attr.value = noDisplayThemeId;
            } else if ("authorities".equals(attr.name.data) && attr.value instanceof StringItem) {
                ((StringItem) attr.value).data = projectConfig.getPackageName() + ".fileprovider";
            } else {
                super.onAttr(attr);
            }
        }
    }

    private static void doDir(
            String prefix,
            File dir,
            ZipOutputStream zos,
            DigestOutputStream dos
    ) throws IOException {
        zos.putNextEntry(new ZipEntry(prefix));
        zos.closeEntry();
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File f : files) {
            if (f.isFile()) {
                doFile(prefix + f.getName(), f, zos, dos);
            } else {
                doDir(prefix + f.getName() + "/", f, zos, dos);
            }
        }
    }

    private static void doFile(String name, File f, ZipOutputStream zos, DigestOutputStream dos)
            throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        InputStream fis = FileUtils.openInputStream(f);
        IOUtils.copy(fis, dos);
        IOUtils.closeQuietly(fis);
        zos.closeEntry();
    }

    /**
     * 原 Kotlin {@code companion object}。
     */
    public static final class Companion {

        private static final String NO_SIGN_APK_SUFFIX = "_no-sign.apk";

        private static final Pattern stripPattern = Pattern.compile("^META-INF/(.*)[.](SF|RSA|DSA|MF)$");

        private static final String TAG = "ApkBuilder";

        private Companion() {
        }
    }

    public static final Companion Companion = new Companion();

}
