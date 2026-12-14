package org.autojs.autojs.ui.main;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import org.autojs.autojs.ui.main.scripts.ScriptListFragment;
import org.autojs.autojs.ui.main.task.TaskManagerFragmentKt;
import org.autojs.autojs.ui.main.web.EditorAppManager;

/**
 * 由 Kotlin 文件 {@code ViewPager2Adapter.kt} 转换而来。
 */
public class ViewPager2Adapter extends FragmentStateAdapter {

    private final ScriptListFragment scriptListFragment;
    private final TaskManagerFragmentKt taskManagerFragment;
    private final EditorAppManager webViewFragment;

    public ViewPager2Adapter(FragmentActivity fragmentActivity,
                             ScriptListFragment scriptListFragment,
                             TaskManagerFragmentKt taskManagerFragment,
                             EditorAppManager webViewFragment) {
        super(fragmentActivity);
        this.scriptListFragment = scriptListFragment;
        this.taskManagerFragment = taskManagerFragment;
        this.webViewFragment = webViewFragment;
    }

    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0:
                return scriptListFragment;
            case 1:
                return taskManagerFragment;
            default:
                return webViewFragment;
        }
    }

    @Override
    public int getItemCount() {
        return 3;
    }
}
