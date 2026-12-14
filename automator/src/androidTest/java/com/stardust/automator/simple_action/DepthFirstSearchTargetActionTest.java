package com.stardust.automator.simple_action;

import static org.junit.Assert.assertEquals;

import android.view.accessibility.AccessibilityNodeInfo;

import com.stardust.automator.UiObject;
import com.stardust.automator.simple_action.FilterAction.Filter;
import com.stardust.automator.test.TestUiObject;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by Stardust on 2017/5/5.
 */
public class DepthFirstSearchTargetActionTest {

    @Test
    public void perform() {
        DepthFirstSearchTargetAction action = new DepthFirstSearchTargetAction(
                AccessibilityNodeInfo.ACTION_CLICK, new Filter() {
            @Override
            public List<UiObject> filter(UiObject root) {
                List<UiObject> list = new ArrayList<>();
                for (int i = 0; i < root.getChildCount(); i++) {
                    UiObject child = root.child(i);
                    if (child != null) {
                        list.add(child);
                    }
                }
                return list;
            }
        });
        TestUiObject root = new TestUiObject(5);
        action.perform(root);
        System.out.println(TestUiObject.max);
        assertEquals(1, (long) TestUiObject.count);
    }

}
