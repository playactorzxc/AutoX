package org.autojs.autojs.model.project;

import com.stardust.autojs.project.ProjectConfig;
import com.stardust.pio.PFiles;

import java.io.File;
import java.io.IOException;

public class ProjectTemplate {

    private final ProjectConfig mProjectConfig;
    private final File mProjectDir;

    public ProjectTemplate(ProjectConfig mProjectConfig, File mProjectDir) {
        this.mProjectConfig = mProjectConfig;
        this.mProjectDir = mProjectDir;
    }

    /**
     * 原 Kotlin 挂起函数 {@code suspend fun newProject(): File = withContext(Dispatchers.IO) { ... }}，
     * 按转换规约 §3-A 改为同步实现（不再切换到 IO 线程）。
     */
    public File newProject() throws IOException {
        mProjectDir.mkdirs();
        PFiles.write(
                ProjectConfig.Companion.configFileOfDir(mProjectDir.getPath(), ProjectConfig.CONFIG_FILE_NAME),
                mProjectConfig.toJson()
        );
        new File(mProjectDir, mProjectConfig.getMainScript()).createNewFile();
        return mProjectDir;
    }
}
