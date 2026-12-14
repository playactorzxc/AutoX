package org.autojs.autojs.ui.floating.layoutinspector;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import com.stardust.util.ViewUtil;
import com.stardust.view.accessibility.NodeInfo;

import org.autojs.autojs.ui.widget.LevelBeamView;
import org.autojs.autoxjs.R;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Stack;

import kotlin.Unit;
import kotlin.jvm.functions.Function2;
import pl.openrnd.multilevellistview.ItemInfo;
import pl.openrnd.multilevellistview.MultiLevelListAdapter;
import pl.openrnd.multilevellistview.MultiLevelListView;
import pl.openrnd.multilevellistview.NestType;
import pl.openrnd.multilevellistview.OnItemClickListener;

/**
 * Created by Stardust on 2017/3/10.
 * <p>
 * 由 Kotlin 文件 {@code LayoutHierarchyView.kt} 转换而来。
 */
public class LayoutHierarchyView extends MultiLevelListView {

    /**
     * 由 Kotlin 文件 {@code LayoutHierarchyView.kt} 转换而来。
     */
    public interface OnItemLongClickListener {
        void onItemLongClick(View view, NodeInfo nodeInfo);
    }

    private Adapter mAdapter;
    private Function2<View, NodeInfo, Unit> mOnItemLongClickListener;
    private Function2<View, MotionEvent, Boolean> onItemTouchListener;

    private final AdapterView.OnItemLongClickListener mOnItemLongClickListenerProxy =
            (parent, view, position, id) -> {
                NodeInfo nodeInfo = ((ViewHolder) view.getTag()).getNodeInfo();
                if (nodeInfo != null) {
                    Function2<View, NodeInfo, Unit> listener = mOnItemLongClickListener;
                    if (listener != null) {
                        listener.invoke(view, nodeInfo);
                    }
                    return true;
                }
                return false;
            };

    private Paint boundsPaint;
    private int[] mBoundsInScreen;
    private int mStatusBarHeight = 0;
    private NodeInfo mClickedNodeInfo;
    private View mClickedView;
    private Drawable mOriginalBackground;
    private boolean mShowClickedNodeBounds = false;
    private int mClickedColor = -0x664d4c49;
    private NodeInfo mRootNode;
    private final Set<NodeInfo> mInitiallyExpandedNodes = new HashSet<>();

    public LayoutHierarchyView(Context context) {
        super(context);
        init();
    }

    public LayoutHierarchyView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public LayoutHierarchyView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        init();
    }

    public void setShowClickedNodeBounds(boolean showClickedNodeBounds) {
        mShowClickedNodeBounds = showClickedNodeBounds;
    }

    public void setClickedColor(int clickedColor) {
        mClickedColor = clickedColor;
    }

    public Paint getBoundsPaint() {
        return boundsPaint;
    }

    private void setBoundsPaint(Paint boundsPaint) {
        this.boundsPaint = boundsPaint;
    }

    public int getMStatusBarHeight() {
        return mStatusBarHeight;
    }

    public void setMStatusBarHeight(int mStatusBarHeight) {
        this.mStatusBarHeight = mStatusBarHeight;
    }

    public NodeInfo getMClickedNodeInfo() {
        return mClickedNodeInfo;
    }

    public void setMClickedNodeInfo(NodeInfo mClickedNodeInfo) {
        this.mClickedNodeInfo = mClickedNodeInfo;
    }

    public boolean getMShowClickedNodeBounds() {
        return mShowClickedNodeBounds;
    }

    public void setMShowClickedNodeBounds(boolean mShowClickedNodeBounds) {
        this.mShowClickedNodeBounds = mShowClickedNodeBounds;
    }

    @SuppressLint("ClickableViewAccessibility")
    private void init() {
        mAdapter = new Adapter();
        setAdapter(mAdapter);
        setNestType(NestType.MULTIPLE);
        ListView listView = (ListView) getChildAt(0);
        listView.setOnTouchListener((view, motionEvent) -> {
            Function2<View, MotionEvent, Boolean> listener = onItemTouchListener;
            if (listener == null) {
                return false;
            }
            Boolean result = listener.invoke(view, motionEvent);
            return result != null && result;
        });
        listView.setOnItemLongClickListener(mOnItemLongClickListenerProxy);
        setWillNotDraw(false);
        initPaint();
        setOnItemClickListener(new OnItemClickListener() {
            @Override
            public void onItemClicked(MultiLevelListView parent, View view, Object item, ItemInfo itemInfo) {
                setClickedItem(view, (NodeInfo) item);
            }

            @Override
            public void onGroupItemClicked(MultiLevelListView parent, View view, Object item, ItemInfo itemInfo) {
                setClickedItem(view, (NodeInfo) item);
            }
        });
    }

    private void setClickedItem(View view, NodeInfo item) {
        mClickedNodeInfo = item;
        if (mClickedView == null) {
            mOriginalBackground = view.getBackground();
        } else {
            mClickedView.setBackground(mOriginalBackground);
        }
        view.setBackgroundColor(mClickedColor);
        mClickedView = view;
        invalidate();
    }

    private void initPaint() {
        boundsPaint = new Paint();
        boundsPaint.setColor(Color.DKGRAY);
        boundsPaint.setStyle(Paint.Style.STROKE);
        boundsPaint.setAntiAlias(true);
        boundsPaint.setStrokeWidth(3f);
        mStatusBarHeight = ViewUtil.getStatusBarHeight(getContext());
    }

    public void setRootNode(NodeInfo rootNodeInfo) {
        mRootNode = rootNodeInfo;
        mAdapter.setDataItems(Collections.singletonList(rootNodeInfo));
        mClickedNodeInfo = null;
        mInitiallyExpandedNodes.clear();
    }

    public void setOnItemTouchListener(Function2<View, MotionEvent, Boolean> listener) {
        onItemTouchListener = listener;
    }

    public void setOnItemLongClickListener(Function2<View, NodeInfo, Unit> onNodeInfoSelectListener) {
        mOnItemLongClickListener = onNodeInfoSelectListener;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (mBoundsInScreen == null) {
            mBoundsInScreen = new int[4];
            getLocationOnScreen(mBoundsInScreen);
            mStatusBarHeight = mBoundsInScreen[1];
        }
        if (mShowClickedNodeBounds && mClickedNodeInfo != null) {
            LayoutBoundsView.drawRect(
                    canvas,
                    mClickedNodeInfo.getBoundsInScreen(),
                    mStatusBarHeight,
                    boundsPaint
            );
        }
    }

    public void setSelectedNode(NodeInfo selectedNode) {
        mInitiallyExpandedNodes.clear();
        Stack<NodeInfo> parents = new Stack<>();
        searchNodeParents(selectedNode, mRootNode, parents);
        mClickedNodeInfo = parents.peek();
        mInitiallyExpandedNodes.addAll(parents);
        mAdapter.reloadData();
    }

    private boolean searchNodeParents(NodeInfo nodeInfo, NodeInfo rootNode, Stack<NodeInfo> stack) {
        stack.push(rootNode);
        if (nodeInfo == rootNode) {
            return true;
        }
        boolean found = false;
        for (NodeInfo child : rootNode.getChildren()) {
            if (searchNodeParents(nodeInfo, child, stack)) {
                found = true;
                break;
            }
        }
        if (!found) {
            stack.pop();
        }
        return found;
    }

    /**
     * 由 Kotlin 文件 {@code LayoutHierarchyView.kt} 转换而来。
     */
    private class ViewHolder {

        private TextView nameView;
        private TextView infoView;
        private ImageView arrowView;
        private LevelBeamView levelBeamView;
        private NodeInfo nodeInfo;

        ViewHolder(View view) {
            infoView = (TextView) view.findViewById(R.id.dataItemInfo);
            nameView = (TextView) view.findViewById(R.id.dataItemName);
            arrowView = (ImageView) view.findViewById(R.id.dataItemArrow);
            levelBeamView = (LevelBeamView) view.findViewById(R.id.dataItemLevelBeam);
        }

        public TextView getNameView() {
            return nameView;
        }

        public void setNameView(TextView nameView) {
            this.nameView = nameView;
        }

        public TextView getInfoView() {
            return infoView;
        }

        public void setInfoView(TextView infoView) {
            this.infoView = infoView;
        }

        public ImageView getArrowView() {
            return arrowView;
        }

        public void setArrowView(ImageView arrowView) {
            this.arrowView = arrowView;
        }

        public LevelBeamView getLevelBeamView() {
            return levelBeamView;
        }

        public void setLevelBeamView(LevelBeamView levelBeamView) {
            this.levelBeamView = levelBeamView;
        }

        public NodeInfo getNodeInfo() {
            return nodeInfo;
        }

        public void setNodeInfo(NodeInfo nodeInfo) {
            this.nodeInfo = nodeInfo;
        }
    }

    /**
     * 由 Kotlin 文件 {@code LayoutHierarchyView.kt} 转换而来。
     */
    private class Adapter extends MultiLevelListAdapter {

        @Override
        protected List<?> getSubObjects(Object object) {
            return ((NodeInfo) object).getChildren();
        }

        @Override
        protected boolean isExpandable(Object object) {
            return !((NodeInfo) object).getChildren().isEmpty();
        }

        @Override
        protected boolean isInitiallyExpanded(Object object) {
            return mInitiallyExpandedNodes.contains(object);
        }

        @Override
        public View getViewForObject(Object object, View convertView, ItemInfo itemInfo) {
            NodeInfo nodeInfo = (NodeInfo) object;
            ViewHolder viewHolder;
            View convertView1;
            if (convertView != null) {
                viewHolder = (ViewHolder) convertView.getTag();
                convertView1 = convertView;
            } else {
                View convertView2 =
                        LayoutInflater.from(getContext()).inflate(R.layout.layout_hierarchy_view_item, null);
                viewHolder = new ViewHolder(convertView2);
                convertView2.setTag(viewHolder);
                convertView1 = convertView2;
            }

            viewHolder.getNameView().setText(simplifyClassName(nodeInfo.getClassName()));
            viewHolder.setNodeInfo(nodeInfo);
            if (viewHolder.getInfoView().getVisibility() == VISIBLE) {
                viewHolder.getInfoView().setText(getItemInfoDsc(itemInfo));
            }
            if (itemInfo.isExpandable() && !isAlwaysExpanded()) {
                viewHolder.getArrowView().setVisibility(VISIBLE);
                viewHolder.getArrowView().setImageResource(
                        itemInfo.isExpanded() ? R.drawable.arrow_up : R.drawable.arrow_down);
            } else {
                viewHolder.getArrowView().setVisibility(GONE);
            }
            viewHolder.getLevelBeamView().setLevel(itemInfo.getLevel());
            if (nodeInfo == mClickedNodeInfo) {
                setClickedItem(convertView1, nodeInfo);
            }
            return convertView1;
        }

        private String simplifyClassName(CharSequence className) {
            if (className == null) {
                return null;
            }
            String s = className.toString();
            if (s.startsWith("android.widget.")) {
                s = s.substring(15);
            }
            return s;
        }

        private String getItemInfoDsc(ItemInfo itemInfo) {
            StringBuilder builder = new StringBuilder();
            builder.append(
                    String.format(
                            Locale.getDefault(), "level[%d], idx in level[%d/%d]",
                            itemInfo.getLevel() + 1,  /*Indexing starts from 0*/
                            itemInfo.getIdxInLevel() + 1 /*Indexing starts from 0*/,
                            itemInfo.getLevelSize()
                    )
            );
            if (itemInfo.isExpandable()) {
                builder.append(String.format(", expanded[%b]", itemInfo.isExpanded()));
            }
            return builder.toString();
        }
    }
}
