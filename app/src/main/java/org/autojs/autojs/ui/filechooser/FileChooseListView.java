package org.autojs.autojs.ui.filechooser;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.SimpleItemAnimator;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.OnClick;
import com.stardust.pio.PFile;
import com.stardust.pio.PFiles;

import org.autojs.autoxjs.R;
import org.autojs.autojs.model.explorer.ExplorerItem;
import org.autojs.autojs.model.explorer.ExplorerPage;
import org.autojs.autojs.model.script.ScriptFile;
import org.autojs.autojs.ui.explorer.ExplorerViewHelper;
import org.autojs.autojs.ui.explorer.ExplorerViewKt;
import org.autojs.autojs.ui.widget.BindableViewHolder;
import org.autojs.autojs.ui.widget.CheckBoxCompat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by Stardust on 2017/10/19.
 * <p>
 * 由 Kotlin 文件 {@code FileChooseListView.kt} 转换而来。
 */
public class FileChooseListView extends ExplorerViewKt {

    private int mMaxChoice = 1;
    private final Map<PFile, Integer> mSelectedFiles = new LinkedHashMap<>();
    private boolean mCanChooseDir = false;

    public FileChooseListView(Context context) {
        super(context);
        init();
    }

    public FileChooseListView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public void setMaxChoice(int maxChoice) {
        mMaxChoice = maxChoice;
    }

    public void setCanChooseDir(boolean canChooseDir) {
        mCanChooseDir = canChooseDir;
    }

    public List<PFile> getSelectedFiles() {
        List<PFile> list = new ArrayList<>(mSelectedFiles.size());
        for (PFile key : mSelectedFiles.keySet()) {
            list.add(key);
        }
        return list;
    }

    private void init() {
        if (getExplorerItemListView().getItemAnimator() instanceof SimpleItemAnimator) {
            ((SimpleItemAnimator) getExplorerItemListView().getItemAnimator())
                    .setSupportsChangeAnimations(false);
        }
    }

    @Override
    protected BindableViewHolder<Object> onCreateViewHolder(
            LayoutInflater inflater,
            ViewGroup parent,
            int viewType
    ) {
        switch (viewType) {
            case VIEW_TYPE_ITEM:
                return new ExplorerItemViewHolder(
                        inflater.inflate(
                                R.layout.file_choose_list_file,
                                parent,
                                false
                        )
                );
            case VIEW_TYPE_PAGE:
                return new ExplorerPageViewHolder(
                        inflater.inflate(
                                R.layout.file_choose_list_directory,
                                parent,
                                false
                        )
                );
            default:
                return super.onCreateViewHolder(inflater, parent, viewType);
        }
    }

    private void check(ScriptFile file, int position) {
        if (mSelectedFiles.size() == mMaxChoice) {
            Map.Entry<PFile, Integer> entry = mSelectedFiles.entrySet().iterator().next();
            PFile key = entry.getKey();
            int positionOfItemToUncheck = entry.getValue();
            mSelectedFiles.remove(key);
            getExplorerItemListView().getAdapter().notifyItemChanged(positionOfItemToUncheck);
        }
        mSelectedFiles.put(file, position);
    }

    /**
     * 由 Kotlin 文件 {@code FileChooseListView.kt} 转换而来。
     */
    @SuppressLint("NonConstantResourceId")
    public class ExplorerItemViewHolder extends BindableViewHolder<Object> {

        @BindView(R.id.name)
        public TextView mName;

        @BindView(R.id.first_char)
        public TextView mFirstChar;

        @BindView(R.id.checkbox)
        public CheckBoxCompat mCheckBox;

        @BindView(R.id.desc)
        public TextView mDesc;

        private GradientDrawable mFirstCharBackground;
        private ExplorerItem mExplorerItem;

        public ExplorerItemViewHolder(View itemView) {
            super(itemView);
            ButterKnife.bind(this, itemView);
            mFirstCharBackground = (GradientDrawable) mFirstChar.getBackground();
        }

        @Override
        public void bind(Object item, int position) {
            if (!(item instanceof ExplorerItem)) {
                return;
            }
            mExplorerItem = (ExplorerItem) item;
            mName.setText(ExplorerViewHelper.getDisplayName((ExplorerItem) item));
            mDesc.setText(PFiles.getHumanReadableSize(((ExplorerItem) item).getSize()));
            mFirstChar.setText(ExplorerViewHelper.getIconText((ExplorerItem) item));
            mFirstCharBackground.setColor(ExplorerViewHelper.getIconColor((ExplorerItem) item));
            mCheckBox.setChecked(
                    mSelectedFiles.containsKey(mExplorerItem.toScriptFile()),
                    false
            );
        }

        @OnClick(R.id.item)
        public void onItemClick() {
            mCheckBox.toggle();
        }

        @OnCheckedChanged(R.id.checkbox)
        public void onCheckedChanged() {
            if (mCheckBox.isChecked()) {
                check(mExplorerItem.toScriptFile(), getAbsoluteAdapterPosition());
            } else {
                mSelectedFiles.remove(mExplorerItem.toScriptFile());
            }
        }

        public GradientDrawable getMFirstCharBackground() {
            return mFirstCharBackground;
        }

        public void setMFirstCharBackground(GradientDrawable mFirstCharBackground) {
            this.mFirstCharBackground = mFirstCharBackground;
        }
    }

    /**
     * 由 Kotlin 文件 {@code FileChooseListView.kt} 转换而来。
     */
    @SuppressLint("NonConstantResourceId")
    public class ExplorerPageViewHolder extends BindableViewHolder<Object> {

        @BindView(R.id.name)
        public TextView mName;

        @BindView(R.id.checkbox)
        public CheckBoxCompat mCheckBox;

        @BindView(R.id.icon)
        public ImageView mIcon;

        private ExplorerPage mExplorerPage;

        public ExplorerPageViewHolder(View itemView) {
            super(itemView);
            ButterKnife.bind(this, itemView);
            mCheckBox.setVisibility(mCanChooseDir ? VISIBLE : GONE);
        }

        @Override
        public void bind(Object data0, int position) {
            if (!(data0 instanceof ExplorerPage)) {
                return;
            }
            mExplorerPage = (ExplorerPage) data0;
            mName.setText(ExplorerViewHelper.getDisplayName((ExplorerPage) data0));
            mIcon.setImageResource(ExplorerViewHelper.getIcon((ExplorerPage) data0));
            if (mCanChooseDir) {
                mCheckBox.setChecked(mSelectedFiles.containsKey(mExplorerPage.toScriptFile()), false);
            }
        }

        @OnClick(R.id.item)
        public void onItemClick() {
            enterDirectChildPage(mExplorerPage);
        }

        @OnCheckedChanged(R.id.checkbox)
        public void onCheckedChanged() {
            if (mCheckBox.isChecked()) {
                check(mExplorerPage.toScriptFile(), getAbsoluteAdapterPosition());
            } else {
                mSelectedFiles.remove(mExplorerPage.toScriptFile());
            }
        }
    }
}
