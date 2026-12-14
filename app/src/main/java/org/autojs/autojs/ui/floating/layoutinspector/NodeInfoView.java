package org.autojs.autojs.ui.floating.layoutinspector;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.stardust.util.ArrayKt;
import com.stardust.util.ClipboardUtil;
import com.stardust.view.accessibility.NodeInfo;
import com.yqritc.recyclerviewflexibledivider.HorizontalDividerItemDecoration;

import org.autojs.autoxjs.R;

import java.lang.reflect.Field;

/**
 * Created by Stardust on 2017/3/10.
 * <p>
 * 由 Kotlin 文件 {@code NodeInfoView.kt} 转换而来。
 */
public class NodeInfoView extends RecyclerView {

    private static final String[] FIELD_NAMES = ArrayKt.sortedArrayOf(
            "id",
            "idHex",
            "fullId",
            "bounds",
            "depth",
            "desc",
            "className",
            "packageName",
            "text",
            "drawingOrder",
            "accessibilityFocused",
            "checked",
            "clickable",
            "contextClickable",
            "dismissable",
            "editable",
            "enabled",
            "focusable",
            "indexInParent",
            "longClickable",
            "row",
            "rowCount",
            "rowSpan",
            "column",
            "columnCount",
            "columnSpan",
            "selected",
            "scrollable");

    private static final Field[] FIELDS = createFields();

    private final String[][] mData = new String[FIELDS.length + 1][2];

    public NodeInfoView(Context context) {
        super(context);
        init();
    }

    public NodeInfoView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public NodeInfoView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        init();
    }

    private static Field[] createFields() {
        Field[] fields = new Field[FIELD_NAMES.length];
        for (int i = 0; i < FIELD_NAMES.length; i++) {
            Field field = null;
            try {
                field = NodeInfo.class.getDeclaredField(FIELD_NAMES[i]);
            } catch (NoSuchFieldException e) {
                throw new RuntimeException(e);
            }
            field.setAccessible(true);
            fields[i] = field;
        }
        return fields;
    }

    public void setNodeInfo(NodeInfo nodeInfo) {
        for (int i = 0; i < FIELDS.length; i++) {
            try {
                Object value = FIELDS[i].get(nodeInfo);
                mData[i + 1][1] = value == null ? "" : value.toString();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }

        }
        getAdapter().notifyDataSetChanged();
    }

    private void init() {
        initData();
        setAdapter(new Adapter());
        setLayoutManager(new LinearLayoutManager(getContext()));
        addItemDecoration(new HorizontalDividerItemDecoration.Builder(getContext())
                .color(0x1e000000)
                .size(2)
                .build());
    }

    private void initData() {
        mData[0][0] = getResources().getString(R.string.text_attribute);
        mData[0][1] = getResources().getString(R.string.text_value);
        for (int i = 1; i < mData.length; i++) {
            mData[i][0] = FIELD_NAMES[i - 1];
            mData[i][1] = "";
        }
    }

    /**
     * 由 Kotlin 文件 {@code NodeInfoView.kt} 转换而来。
     */
    private class Adapter extends RecyclerView.Adapter<ViewHolder> {

        static final int VIEW_TYPE_HEADER = 0;
        static final int VIEW_TYPE_ITEM = 1;

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            int layoutRes = viewType == VIEW_TYPE_HEADER
                    ? R.layout.node_info_view_header : R.layout.node_info_view_item;
            return new ViewHolder(LayoutInflater.from(parent.getContext())
                    .inflate(layoutRes, parent, false));
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            holder.getAttrName().setText(mData[position][0]);
            holder.getAttrValue().setText(mData[position][1]);
        }

        @Override
        public int getItemCount() {
            return mData.length;
        }

        @Override
        public int getItemViewType(int position) {
            return position == 0 ? VIEW_TYPE_HEADER : VIEW_TYPE_ITEM;
        }
    }

    /**
     * 由 Kotlin 文件 {@code NodeInfoView.kt} 转换而来。
     */
    public class ViewHolder extends RecyclerView.ViewHolder {

        private final TextView attrName;
        private final TextView attrValue;

        public ViewHolder(View itemView) {
            super(itemView);
            this.attrName = itemView.findViewById(R.id.name);
            this.attrValue = itemView.findViewById(R.id.value);
            itemView.setOnClickListener(v -> {
                int pos = getAdapterPosition();
                if (pos < 1 || pos >= mData.length) {
                    return;
                }
                ClipboardUtil.setClip(getContext(), mData[pos][0] + "(\"" + mData[pos][1] + "\")");
                Snackbar.make(NodeInfoView.this, R.string.text_already_copy_to_clip, Snackbar.LENGTH_SHORT).show();
            });
        }

        public TextView getAttrName() {
            return attrName;
        }

        public TextView getAttrValue() {
            return attrValue;
        }
    }

    /**
     * 由 Kotlin {@code companion object} 转换而来，保留 {@code NodeInfoView.Companion} 形态。
     */
    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }
    }

    public static final Companion Companion = new Companion();
}
