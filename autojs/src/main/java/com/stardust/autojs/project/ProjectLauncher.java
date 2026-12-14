package com.stardust.autojs.project;

import com.stardust.autojs.ScriptEngineService;
import com.stardust.autojs.execution.ExecutionConfig;
import com.stardust.autojs.script.JavaScriptFileSource;

import java.io.File;

/**
 * Modified by wilinz on 2022/5/23
 */
public class ProjectLauncher {

    private final String mProjectDir;
    private final ProjectConfig mProjectConfig;
    private final File mMainScriptFile;

    public ProjectLauncher(String mProjectDir) {
        this.mProjectDir = mProjectDir;
        ProjectConfig config = ProjectConfig.fromProject(new File(mProjectDir));
        if (config == null) {
            throw new NullPointerException("project config is null");
        }
        this.mProjectConfig = config;
        this.mMainScriptFile = new File(mProjectDir, mProjectConfig.getMainScript());
    }

    public void launch(ScriptEngineService service) {
        ExecutionConfig config = new ExecutionConfig();
        config.setWorkingDirectory(mProjectDir);
        config.getScriptConfig().setFeatures(mProjectConfig.getFeatures());
        service.execute(new JavaScriptFileSource(mMainScriptFile), config);
    }
}
