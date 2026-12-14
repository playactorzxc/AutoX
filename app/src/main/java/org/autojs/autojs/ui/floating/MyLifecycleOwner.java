package org.autojs.autojs.ui.floating;

import android.os.Bundle;

import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleRegistry;
import androidx.savedstate.SavedStateRegistry;
import androidx.savedstate.SavedStateRegistryController;
import androidx.savedstate.SavedStateRegistryOwner;

/**
 * 由 Kotlin 文件 {@code MyLifecycleOwner.kt} 转换而来。
 * <p>
 * Kotlin 的 {@code internal} 修饰符只影响编译期可见性，转换后按公开类处理。
 */
public class MyLifecycleOwner implements SavedStateRegistryOwner {

    private final LifecycleRegistry mLifecycleRegistry = new LifecycleRegistry(this);
    private final SavedStateRegistryController mSavedStateRegistryController =
            SavedStateRegistryController.create(this);

    /**
     * @return True if the Lifecycle has been initialized.
     */
    public boolean isInitialized() {
        return true;
    }

    @Override
    public SavedStateRegistry getSavedStateRegistry() {
        return mSavedStateRegistryController.getSavedStateRegistry();
    }

    @Override
    public Lifecycle getLifecycle() {
        return mLifecycleRegistry;
    }

    public void setCurrentState(Lifecycle.State state) {
        mLifecycleRegistry.setCurrentState(state);
    }

    public void handleLifecycleEvent(Lifecycle.Event event) {
        mLifecycleRegistry.handleLifecycleEvent(event);
    }

    public void performRestore(Bundle savedState) {
        mSavedStateRegistryController.performRestore(savedState);
    }

    public void performSave(Bundle outBundle) {
        mSavedStateRegistryController.performSave(outBundle);
    }
}
