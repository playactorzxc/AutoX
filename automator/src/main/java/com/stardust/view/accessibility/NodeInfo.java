package com.stardust.view.accessibility;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Rect;

import androidx.annotation.Keep;

import android.view.accessibility.AccessibilityNodeInfo;

import com.stardust.automator.UiObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Created by Stardust on 2017/3/10.
 */
@Keep
public class NodeInfo {

    private final ArrayList<NodeInfo> children = new ArrayList<>();

    private final Rect boundsInScreen = new Rect();

    private final Rect boundsInParent = new Rect();

    private String id = null;

    private String idHex = null;

    private String fullId = null;

    private String desc = null;

    private String className = null;

    private String packageName = null;

    private String text;

    private int depth = 0;

    private int drawingOrder = 0;

    private boolean accessibilityFocused = false;

    private boolean checked = false;

    private boolean clickable = false;

    private boolean contextClickable = false;

    private boolean dismissable = false;

    private boolean editable = false;

    private boolean enabled = false;

    private boolean focusable = false;

    private boolean longClickable = false;

    private int row = 0;

    private int column = 0;

    private int rowCount = 0;

    private int columnCount = 0;

    private int rowSpan = 0;

    private int columnSpan = 0;

    private boolean selected = false;

    private boolean scrollable = false;

    private String bounds;

    private boolean checkable = false;

    private boolean focused = false;

    private boolean visibleToUser = false;

    private int indexInParent = 0;

    private NodeInfo parent;

    public NodeInfo(Resources resources, UiObject node, NodeInfo parent) {
        this.parent = parent;

        fullId = node.getViewIdResourceName();
        id = simplifyId(fullId);
        desc = node.desc();
        className = node.className();
        packageName = node.packageName();
        text = node.text();

        depth = node.depth();
        drawingOrder = node.getDrawingOrder();

        row = node.row();
        column = node.column();
        rowCount = node.rowCount();
        columnCount = node.columnCount();
        rowSpan = node.rowSpan();
        columnSpan = node.columnSpan();

        accessibilityFocused = node.isAccessibilityFocused();
        checked = node.isChecked();
        checkable = node.isCheckable();
        clickable = node.isClickable();
        contextClickable = node.isContextClickable();
        dismissable = node.isDismissable();
        enabled = node.isEnabled();
        editable = node.isEditable();
        focusable = node.isFocusable();
        focused = node.focused();
        longClickable = node.isLongClickable();
        selected = node.isSelected();
        scrollable = node.isScrollable();
        visibleToUser = node.visibleToUser();
        node.getBoundsInScreen(boundsInScreen);
        node.getBoundsInParent(boundsInParent);
        bounds = boundsToString(boundsInScreen);
        indexInParent = node.indexInParent();
        if (resources != null && packageName != null && fullId != null) {
            idHex = "0x" + Integer.toHexString(resources.getIdentifier(fullId, null, null));
        }
    }

    private String simplifyId(String idResourceName) {
        if (idResourceName == null)
            return null;
        int i = idResourceName.indexOf('/');
        return idResourceName.substring(i + 1);
    }

    public List<NodeInfo> getChildren() {
        return children;
    }

    public NodeInfo getParent() {
        return parent;
    }

    public void setParent(NodeInfo parent) {
        this.parent = parent;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getIdHex() {
        return idHex;
    }

    public void setIdHex(String idHex) {
        this.idHex = idHex;
    }

    public String getFullId() {
        return fullId;
    }

    public void setFullId(String fullId) {
        this.fullId = fullId;
    }

    public String getDesc() {
        return desc;
    }

    public void setDesc(String desc) {
        this.desc = desc;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public int getDepth() {
        return depth;
    }

    public void setDepth(int depth) {
        this.depth = depth;
    }

    public int getDrawingOrder() {
        return drawingOrder;
    }

    public void setDrawingOrder(int drawingOrder) {
        this.drawingOrder = drawingOrder;
    }

    public boolean getAccessibilityFocused() {
        return accessibilityFocused;
    }

    public void setAccessibilityFocused(boolean accessibilityFocused) {
        this.accessibilityFocused = accessibilityFocused;
    }

    public boolean getChecked() {
        return checked;
    }

    public void setChecked(boolean checked) {
        this.checked = checked;
    }

    public boolean getClickable() {
        return clickable;
    }

    public void setClickable(boolean clickable) {
        this.clickable = clickable;
    }

    public boolean getContextClickable() {
        return contextClickable;
    }

    public void setContextClickable(boolean contextClickable) {
        this.contextClickable = contextClickable;
    }

    public boolean getDismissable() {
        return dismissable;
    }

    public void setDismissable(boolean dismissable) {
        this.dismissable = dismissable;
    }

    public boolean getEditable() {
        return editable;
    }

    public void setEditable(boolean editable) {
        this.editable = editable;
    }

    public boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean getFocusable() {
        return focusable;
    }

    public void setFocusable(boolean focusable) {
        this.focusable = focusable;
    }

    public boolean getLongClickable() {
        return longClickable;
    }

    public void setLongClickable(boolean longClickable) {
        this.longClickable = longClickable;
    }

    public int getRow() {
        return row;
    }

    public void setRow(int row) {
        this.row = row;
    }

    public int getColumn() {
        return column;
    }

    public void setColumn(int column) {
        this.column = column;
    }

    public int getRowCount() {
        return rowCount;
    }

    public void setRowCount(int rowCount) {
        this.rowCount = rowCount;
    }

    public int getColumnCount() {
        return columnCount;
    }

    public void setColumnCount(int columnCount) {
        this.columnCount = columnCount;
    }

    public int getRowSpan() {
        return rowSpan;
    }

    public void setRowSpan(int rowSpan) {
        this.rowSpan = rowSpan;
    }

    public int getColumnSpan() {
        return columnSpan;
    }

    public void setColumnSpan(int columnSpan) {
        this.columnSpan = columnSpan;
    }

    public boolean getSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public boolean getScrollable() {
        return scrollable;
    }

    public void setScrollable(boolean scrollable) {
        this.scrollable = scrollable;
    }

    public Rect getBoundsInScreen() {
        return boundsInScreen;
    }

    public Rect getBoundsInParent() {
        return boundsInParent;
    }

    public String getBounds() {
        return bounds;
    }

    public void setBounds(String bounds) {
        this.bounds = bounds;
    }

    public boolean getCheckable() {
        return checkable;
    }

    public void setCheckable(boolean checkable) {
        this.checkable = checkable;
    }

    public boolean getFocused() {
        return focused;
    }

    public void setFocused(boolean focused) {
        this.focused = focused;
    }

    public boolean getVisibleToUser() {
        return visibleToUser;
    }

    public void setVisibleToUser(boolean visibleToUser) {
        this.visibleToUser = visibleToUser;
    }

    public int getIndexInParent() {
        return indexInParent;
    }

    public void setIndexInParent(int indexInParent) {
        this.indexInParent = indexInParent;
    }

    @Override
    public String toString() {
        return className + "{" +
                "childCount=" + children.size() +
                ", mBoundsInScreen=" + boundsInScreen +
                ", mBoundsInParent=" + boundsInParent +
                ", id='" + id + '\'' +
                ", desc='" + desc + '\'' +
                ", packageName='" + packageName + '\'' +
                ", text='" + text + '\'' +
                ", depth=" + depth +
                ", drawingOrder=" + drawingOrder +
                ", accessibilityFocused=" + accessibilityFocused +
                ", checked=" + checked +
                ", clickable=" + clickable +
                ", contextClickable=" + contextClickable +
                ", dismissable=" + dismissable +
                ", editable=" + editable +
                ", enabled=" + enabled +
                ", focusable=" + focusable +
                ", longClickable=" + longClickable +
                ", row=" + row +
                ", column=" + column +
                ", rowCount=" + rowCount +
                ", columnCount=" + columnCount +
                ", rowSpan=" + rowSpan +
                ", columnSpan=" + columnSpan +
                ", selected=" + selected +
                ", scrollable=" + scrollable +
                ", bounds='" + bounds + '\'' +
                ", checkable=" + checkable +
                ", focused=" + focused +
                ", visibleToUser=" + visibleToUser +
                ", parent=" + (parent != null ? parent.getClassName() : null) +
                '}';
    }

    public static final Companion Companion = new Companion();

    public static final class Companion {

        public static String boundsToString(Rect rect) {
            return rect.toString().replace('-', ',').replace(" ", "").substring(4);
        }


        public static NodeInfo capture(HashMap<String, Resources> resourcesCache, Context context, UiObject uiObject, NodeInfo parent) {
            String pkg = uiObject.packageName();
            Resources resources = null;
            if (pkg != null) {
                resources = resourcesCache.get(pkg);
                if (resources == null) {
                    try {
                        resources = context.getPackageManager().getResourcesForApplication(pkg);
                        resourcesCache.put(pkg, resources);
                    } catch (PackageManager.NameNotFoundException e) {
                        e.printStackTrace();
                    }

                }
            }
            NodeInfo nodeInfo = new NodeInfo(resources, uiObject, parent);
            int childCount = uiObject.getChildCount();
            for (int i = 0; i < childCount; i++) {
                UiObject child = uiObject.child(i);
                if (child != null) {
                    nodeInfo.children.add(capture(resourcesCache, context, child, nodeInfo));
                }
            }
            return nodeInfo;
        }

        public static NodeInfo capture(Context context, AccessibilityNodeInfo root) {
            UiObject r = UiObject.createRoot(root);
            HashMap<String, Resources> resourcesCache = new HashMap<>();
            return capture(resourcesCache, context, r, null);
        }
    }

    public static String boundsToString(Rect rect) {
        return Companion.boundsToString(rect);
    }

    public static NodeInfo capture(Context context, AccessibilityNodeInfo root) {
        return Companion.capture(context, root);
    }

    public static NodeInfo capture(HashMap<String, Resources> resourcesCache, Context context, UiObject uiObject, NodeInfo parent) {
        return Companion.capture(resourcesCache, context, uiObject, parent);
    }
}
