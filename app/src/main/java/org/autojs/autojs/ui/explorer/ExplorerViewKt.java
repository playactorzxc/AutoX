package org.autojs.autojs.ui.explorer;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout.OnRefreshListener;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import com.google.android.material.snackbar.Snackbar;
import com.stardust.pio.PFiles;

import io.reactivex.Observable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;

import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;

import org.autojs.autojs.Pref;
import org.autojs.autojs.model.explorer.Explorer;
import org.autojs.autojs.model.explorer.ExplorerChangeEvent;
import org.autojs.autojs.model.explorer.ExplorerDirPage;
import org.autojs.autojs.model.explorer.ExplorerFileItem;
import org.autojs.autojs.model.explorer.ExplorerItem;
import org.autojs.autojs.model.explorer.ExplorerPage;
import org.autojs.autojs.model.explorer.ExplorerProjectPage;
import org.autojs.autojs.model.explorer.ExplorerSampleItem;
import org.autojs.autojs.model.explorer.ExplorerSamplePage;
import org.autojs.autojs.model.explorer.Explorers;
import org.autojs.autojs.model.script.ScriptFile;
import org.autojs.autojs.model.script.Scripts;
import org.autojs.autojs.theme.widget.ThemeColorSwipeRefreshLayout;
import org.autojs.autojs.tool.Observers;
import org.autojs.autojs.ui.build.BuildActivity;
import org.autojs.autojs.ui.common.ScriptLoopDialog;
import org.autojs.autojs.ui.common.ScriptOperations;
import org.autojs.autojs.ui.viewmodel.ExplorerItemList;
import org.autojs.autojs.ui.viewmodel.ExplorerItemList.SortConfig;
import org.autojs.autojs.ui.widget.BindableViewHolder;
import org.autojs.autojs.workground.WrapContentGridLayoutManger;
import org.autojs.autoxjs.R;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.Stack;

/**
 * 由 Kotlin 文件 {@code ExplorerViewKt.kt} 转换而来。
 */
public class ExplorerViewKt extends ThemeColorSwipeRefreshLayout implements OnRefreshListener,
        PopupMenu.OnMenuItemClickListener, ViewTreeObserver.OnGlobalFocusChangeListener {

    private static final String LOG_TAG = "ExplorerView";
    public static final int VIEW_TYPE_ITEM = 0;
    public static final int VIEW_TYPE_PAGE = 1;
    //category是类别，也即"文件", "文件夹"那两个
    protected static final int VIEW_TYPE_CATEGORY = 2;
    private static final int positionOfCategoryDir = 0;

    private Function2<View, ExplorerItem, Unit> onItemClickListener;
    private Function1<ExplorerItem, Unit> onItemOperatedListener;
    private ExplorerItemList explorerItemList = new ExplorerItemList();
    private RecyclerView explorerItemListView;
    private ExplorerProjectToolbar projectToolbar;
    private final ExplorerAdapter explorerAdapter = new ExplorerAdapter();
    private Function1<ExplorerItem, Boolean> filter;
    protected ExplorerItem selectedItem;
    private Explorer explorer;
    private final Stack<ExplorerPageState> pageStateHistory = new Stack<>();
    private ExplorerPageState currentPageState = new ExplorerPageState();
    private boolean dirSortMenuShowing = false;
    private int directorySpanSize1 = 2;

    public ExplorerViewKt(Context context) {
        super(context);
        init();
    }

    public ExplorerViewKt(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ExplorerPage getCurrentPage() {
        return currentPageState.getCurrentPage();
    }

    public void setRootPage(ExplorerPage page) {
        pageStateHistory.clear();
        setCurrentPageState(new ExplorerPageState(page));
        loadItemList();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK && canGoBack()) {
            goBack();
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    private void setCurrentPageState(ExplorerPageState currentPageState) {
        this.currentPageState = currentPageState;
        if (this.currentPageState.getCurrentPage() instanceof ExplorerProjectPage) {
            projectToolbar.setVisibility(VISIBLE);
            projectToolbar.setProject(currentPageState.getCurrentPage().toScriptFile());
        } else {
            projectToolbar.setVisibility(GONE);
        }
    }

    protected void enterDirectChildPage(ExplorerPage childItemGroup) {
        currentPageState.setScrollY(
                ((LinearLayoutManager) getExplorerItemListView().getLayoutManager()).findLastCompletelyVisibleItemPosition()
        );
        pageStateHistory.push(currentPageState);
        setCurrentPageState(new ExplorerPageState(childItemGroup));
        loadItemList();
    }

    public void setOnItemClickListener(Function2<View, ExplorerItem, Unit> listener) {
        this.onItemClickListener = listener;
    }

    public SortConfig getSortConfig() {
        return explorerItemList.getSortConfig();
    }

    public void setSortConfig(SortConfig sortConfig) {
        explorerItemList.setSortConfig(sortConfig);
    }

    public void setExplorer(Explorer explorer, ExplorerPage rootPage) {
        if (this.explorer != null) {
            this.explorer.unregisterChangeListener(this);
        }
        this.explorer = explorer;
        setRootPage(rootPage);
        this.explorer.registerChangeListener(this);
    }

    public void setExplorer(Explorer explorer, ExplorerPage rootPage, ExplorerPage currentPage) {
        if (this.explorer != null) {
            this.explorer.unregisterChangeListener(this);
        }
        this.explorer = explorer;
        pageStateHistory.clear();
        setCurrentPageState(new ExplorerPageState(rootPage));
        this.explorer.registerChangeListener(this);
        enterChildPage(currentPage);
    }

    public void enterChildPage(ExplorerPage childPage) {
        ScriptFile root = currentPageState.getCurrentPage().toScriptFile();
        ScriptFile dir = childPage.toScriptFile();
        Stack<ScriptFile> dirs = new Stack<>();
        while (dir != root) {
            dir = dir.getParentFile();
            if (dir == null) {
                break;
            }
            dirs.push(dir);
        }
        ExplorerDirPage parent = null;
        while (!dirs.empty()) {
            dir = dirs.pop();
            ExplorerDirPage dirPage = new ExplorerDirPage(dir, parent);
            pageStateHistory.push(new ExplorerPageState(dirPage));
            parent = dirPage;
        }
        setCurrentPageState(new ExplorerPageState(childPage));
        loadItemList();
    }

    public void setOnItemOperatedListener(Function1<ExplorerItem, Unit> listener) {
        this.onItemOperatedListener = listener;
    }

    public boolean canGoBack() {
        return !pageStateHistory.empty();
    }

    public void goBack() {
        setCurrentPageState(pageStateHistory.pop());
        loadItemList();
    }

    public void setDirectorySpanSize(int directorySpanSize) {
        directorySpanSize1 = directorySpanSize;
    }

    public void setFilter(Function1<ExplorerItem, Boolean> filter) {
        this.filter = filter;
        reload();
    }

    public void reload() {
        loadItemList();
    }

    @Override
    public boolean isFocused() {
        return true;
    }

    protected RecyclerView getExplorerItemListView() {
        return explorerItemListView;
    }

    private void setExplorerItemListView(RecyclerView explorerItemListView) {
        this.explorerItemListView = explorerItemListView;
    }

    protected ExplorerItem getSelectedItem() {
        return selectedItem;
    }

    protected void setSelectedItem(ExplorerItem selectedItem) {
        this.selectedItem = selectedItem;
    }

    private void init() {
        Log.d(
                LOG_TAG, "item bg = " + Integer.toHexString(
                ContextCompat.getColor(
                        getContext(), R.color.item_background
                )
        )
        );
        setOnRefreshListener(this);
        inflate(getContext(), R.layout.explorer_view, this);
        setExplorerItemListView(findViewById(R.id.explorer_item_list));
        projectToolbar = findViewById(R.id.project_toolbar);
        initExplorerItemListView();
    }

    private void initExplorerItemListView() {
        getExplorerItemListView().setAdapter(explorerAdapter);
        WrapContentGridLayoutManger manager = new WrapContentGridLayoutManger(getContext(), 2);
        manager.setDebugInfo("ExplorerView");
        manager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                //For directories
                return position > positionOfCategoryDir && position < positionOfCategoryFile()
                        ? directorySpanSize1
                        : 2;
                //For files and category
            }
        });
        getExplorerItemListView().setLayoutManager(manager);
    }

    private int positionOfCategoryFile() {
        return currentPageState.isDirsCollapsed() ? 1 : explorerItemList.groupCount() + 1;
    }

    @SuppressLint({"CheckResult", "NotifyDataSetChanged"})
    private void loadItemList() {
        setRefreshing(true);
        explorer.fetchChildren(currentPageState.getCurrentPage())
                .subscribeOn(Schedulers.io())
                .flatMapObservable(page -> {
                    currentPageState.setCurrentPage(page);
                    return Observable.fromIterable(page);
                })
                .filter(f -> {
                    Function1<ExplorerItem, Boolean> currentFilter = filter;
                    if (currentFilter == null) {
                        return true;
                    }
                    Boolean result = currentFilter.invoke(f);
                    return result != null && result;
                })
                .collectInto(explorerItemList.cloneConfig(), (obj, item) -> obj.add(item))
                .observeOn(Schedulers.computation())
                .doOnSuccess(obj -> obj.sort())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(list -> {
                    explorerItemList = list;
                    explorerAdapter.notifyDataSetChanged();
                    setRefreshing(false);
                    post(() -> getExplorerItemListView().scrollToPosition(currentPageState.getScrollY()));
                });
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onExplorerChange(ExplorerChangeEvent event) {
        if (event.getAction() == ExplorerChangeEvent.ALL) {
            setRootPage(ExplorerDirPage.createRoot(Pref.getScriptDirPath()));
            return;
        }
        String currentDirPath = currentPageState.getCurrentPage().getPath();
        String changedDirPath = event.getPage().getPath();
        ExplorerItem item = event.getItem();
        String changedItemPath = item == null ? null : item.getPath();
        if (currentDirPath.equals(changedItemPath) || currentDirPath.equals(changedDirPath) &&
                event.getAction() == ExplorerChangeEvent.CHILDREN_CHANGE
        ) {
            loadItemList();
            return;
        }
        if (currentDirPath.equals(changedDirPath)) {
            int i;
            switch (event.getAction()) {
                case ExplorerChangeEvent.CHANGE:
                    i = explorerItemList.update(item, event.getNewItem());
                    if (i >= 0) {
                        explorerAdapter.notifyItemChanged(item, i);
                    }
                    break;
                case ExplorerChangeEvent.CREATE:
                    explorerItemList.insertAtFront(event.getNewItem());
                    explorerAdapter.notifyItemInserted(event.getNewItem(), 0);
                    break;
                case ExplorerChangeEvent.REMOVE:
                    i = explorerItemList.remove(item);
                    if (i >= 0) {
                        explorerAdapter.notifyItemRemoved(item, i);
                    }
                    break;
            }
        }
    }

    @Override
    public void onRefresh() {
        explorer.notifyChildrenChanged(currentPageState.getCurrentPage());
        projectToolbar.refresh();
    }

    public ScriptFile getCurrentDirectory() {
        ExplorerPage page = getCurrentPage();
        return page == null ? null : page.toScriptFile();
    }

    @SuppressLint("CheckResult")
    @Override
    public boolean onMenuItemClick(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.rename:
                new ScriptOperations(getContext(), this, getCurrentPage())
                        .rename((ExplorerFileItem) getSelectedItem())
                        .subscribe(Observers.<ExplorerFileItem>emptyObserver());
                break;
            case R.id.delete:
                new ScriptOperations(getContext(), this, getCurrentPage())
                        .delete(getSelectedItem().toScriptFile());
                break;
            case R.id.run_repeatedly:
                new ScriptLoopDialog(getContext(), getSelectedItem().toScriptFile())
                        .show();
                notifyOperated();
                break;
            case R.id.create_shortcut:
                new ScriptOperations(getContext(), this, getCurrentPage())
                        .createShortcut(getSelectedItem().toScriptFile());
                break;
            case R.id.open_by_other_apps:
                Scripts.INSTANCE.openByOtherApps(getSelectedItem().toScriptFile());
                notifyOperated();
                break;
            case R.id.send:
                Scripts.INSTANCE.send(getSelectedItem().toScriptFile());
                notifyOperated();
                break;
            case R.id.timed_task:
                new ScriptOperations(getContext(), this, getCurrentPage())
                        .timedTask(getSelectedItem().toScriptFile());
                notifyOperated();
                break;
            case R.id.action_build_apk:
                BuildActivity.Companion.start(getContext(), getSelectedItem().getPath());
                notifyOperated();
                break;
            case R.id.action_sort_by_date:
                sort(ExplorerItemList.SORT_TYPE_DATE, dirSortMenuShowing);
                break;
            case R.id.action_sort_by_type:
                sort(ExplorerItemList.SORT_TYPE_TYPE, dirSortMenuShowing);
                break;
            case R.id.action_sort_by_name:
                sort(ExplorerItemList.SORT_TYPE_NAME, dirSortMenuShowing);
                break;
            case R.id.action_sort_by_size:
                sort(ExplorerItemList.SORT_TYPE_SIZE, dirSortMenuShowing);
                break;
            case R.id.reset:
                Explorers.Providers.workspace().resetSample(
                        getSelectedItem().toScriptFile()
                ).observeOn(AndroidSchedulers.mainThread())
                        .subscribe(item2 -> {
                            Snackbar.make(
                                    ExplorerViewKt.this,
                                    R.string.text_reset_succeed,
                                    Snackbar.LENGTH_SHORT
                            ).show();
                        }, Observers.toastMessage());
                break;
            default:
                return false;
        }
        return true;
    }

    protected void notifyOperated() {
        Function1<ExplorerItem, Unit> listener = onItemOperatedListener;
        if (listener != null) {
            listener.invoke(getSelectedItem());
        }
    }

    @SuppressLint({"CheckResult", "NotifyDataSetChanged"})
    private void sort(int sortType, boolean isDir) {
        setRefreshing(true);
        Observable.fromCallable(() -> {
            if (isDir) {
                explorerItemList.sortItemGroup(sortType);
            } else {
                explorerItemList.sortFile(sortType);
            }
            return explorerItemList;
        })
                .subscribeOn(Schedulers.computation())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(item -> {
                    explorerAdapter.notifyDataSetChanged();
                    setRefreshing(false);
                });
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (explorer != null) {
            explorer.registerChangeListener(this);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        explorer.unregisterChangeListener(this);
    }

    protected BindableViewHolder<Object> onCreateViewHolder(
            LayoutInflater inflater,
            ViewGroup parent,
            int viewType
    ) {
        switch (viewType) {
            case VIEW_TYPE_ITEM:
                return new ExplorerItemViewHolder(
                        inflater.inflate(
                                R.layout.script_file_list_file,
                                parent,
                                false
                        )
                );
            case VIEW_TYPE_PAGE:
                return new ExplorerPageViewHolder(
                        inflater.inflate(
                                R.layout.script_file_list_directory,
                                parent,
                                false
                        )
                );
            default:
                return new CategoryViewHolder(
                        inflater.inflate(
                                R.layout.script_file_list_category,
                                parent,
                                false
                        )
                );
        }
    }

    /**
     * 由 Kotlin 文件 {@code ExplorerViewKt.kt} 转换而来。
     */
    private class ExplorerAdapter extends RecyclerView.Adapter<BindableViewHolder<Object>> {

        @Override
        public BindableViewHolder<Object> onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater inflater = LayoutInflater.from(getContext());
            return ExplorerViewKt.this.onCreateViewHolder(inflater, parent, viewType);
        }

        @Override
        public void onBindViewHolder(BindableViewHolder<Object> holder, int position) {
            int positionOfCategoryFile = positionOfCategoryFile();
            if (position == positionOfCategoryDir || position == positionOfCategoryFile) {
                holder.bind(position == positionOfCategoryDir, position);
                return;
            }
            if (position < positionOfCategoryFile) {
                holder.bind(explorerItemList.getItemGroup(position - 1), position);
                return;
            }
            holder.bind(
                    explorerItemList.getItem(position - positionOfCategoryFile - 1),
                    position
            );
        }

        @Override
        public int getItemViewType(int position) {
            int positionOfCategoryFile = positionOfCategoryFile();
            if (position == positionOfCategoryDir || position == positionOfCategoryFile) {
                return VIEW_TYPE_CATEGORY;
            } else if (position < positionOfCategoryFile) {
                return VIEW_TYPE_PAGE;
            } else {
                return VIEW_TYPE_ITEM;
            }
        }

        public int getItemPosition(ExplorerItem item, int i) {
            return item instanceof ExplorerPage
                    ? i + positionOfCategoryDir + 1
                    : i + positionOfCategoryFile() + 1;
        }

        public void notifyItemChanged(ExplorerItem item, int i) {
            notifyItemChanged(getItemPosition(item, i));
        }

        public void notifyItemRemoved(ExplorerItem item, int i) {
            notifyItemRemoved(getItemPosition(item, i));
        }

        public void notifyItemInserted(ExplorerItem item, int i) {
            notifyItemInserted(getItemPosition(item, i));
        }

        @Override
        public int getItemCount() {
            int count = 0;
            if (!currentPageState.isDirsCollapsed()) {
                count += explorerItemList.groupCount();
            }
            if (!currentPageState.isFilesCollapsed()) {
                count += explorerItemList.itemCount();
            }
            return count + 2;
        }
    }

    /**
     * 由 Kotlin 文件 {@code ExplorerViewKt.kt} 转换而来。
     */
    @SuppressLint("NonConstantResourceId")
    public class ExplorerItemViewHolder extends BindableViewHolder<Object> {

        @BindView(R.id.name)
        public TextView name;

        @BindView(R.id.first_char)
        public TextView firstChar;

        @BindView(R.id.desc)
        public TextView desc;

        @BindView(R.id.more)
        public View options;

        @BindView(R.id.edit)
        public View edit;

        @BindView(R.id.run)
        public View run;

        private GradientDrawable firstCharBackground;
        private ExplorerItem explorerItem;

        public ExplorerItemViewHolder(View itemView) {
            super(itemView);
            ButterKnife.bind(this, itemView);
            firstCharBackground = (GradientDrawable) firstChar.getBackground();
        }

        public GradientDrawable getFirstCharBackground() {
            return firstCharBackground;
        }

        public void setFirstCharBackground(GradientDrawable firstCharBackground) {
            this.firstCharBackground = firstCharBackground;
        }

        @Override
        public void bind(Object item, int position) {
            if (!(item instanceof ExplorerItem)) {
                return;
            }
            explorerItem = (ExplorerItem) item;
            name.setText(ExplorerViewHelper.getDisplayName((ExplorerItem) item));
            desc.setText(PFiles.getHumanReadableSize(((ExplorerItem) item).getSize()));
            firstChar.setText(ExplorerViewHelper.getIconText((ExplorerItem) item));
            firstCharBackground.setColor(ExplorerViewHelper.getIconColor((ExplorerItem) item));
            edit.setVisibility(((ExplorerItem) item).isEditable() ? VISIBLE : GONE);
            run.setVisibility(((ExplorerItem) item).isExecutable() ? VISIBLE : GONE);
        }

        @OnClick(R.id.item)
        public void onItemClick() {
            Function2<View, ExplorerItem, Unit> listener = onItemClickListener;
            if (listener != null) {
                listener.invoke(itemView, explorerItem);
            }
            notifyOperated();
        }

        @OnClick(R.id.run)
        public void run() {
            Scripts.INSTANCE.run(new ScriptFile(explorerItem.getPath()));
            notifyOperated();
        }

        @OnClick(R.id.edit)
        public void edit() {
            Scripts.INSTANCE.edit(getContext(), new ScriptFile(explorerItem.getPath()));
            notifyOperated();
        }

        @OnClick(R.id.more)
        public void showOptionMenu() {
            setSelectedItem(explorerItem);
            PopupMenu popupMenu = new PopupMenu(getContext(), options);
            popupMenu.inflate(R.menu.menu_script_options);
            android.view.Menu menu = popupMenu.getMenu();
            if (!explorerItem.isExecutable()) {
                menu.removeItem(R.id.run_repeatedly);
                menu.removeItem(R.id.more);
            }
            if (!explorerItem.canDelete()) {
                menu.removeItem(R.id.delete);
            }
            if (!explorerItem.canRename()) {
                menu.removeItem(R.id.rename);
            }
            if (!(explorerItem instanceof ExplorerSampleItem)) {
                menu.removeItem(R.id.reset);
            }
            popupMenu.setOnMenuItemClickListener(ExplorerViewKt.this);
            popupMenu.show();
        }
    }

    /**
     * 由 Kotlin 文件 {@code ExplorerViewKt.kt} 转换而来。
     */
    @SuppressLint("NonConstantResourceId")
    public class ExplorerPageViewHolder extends BindableViewHolder<Object> {

        @BindView(R.id.name)
        public TextView name;

        @BindView(R.id.more)
        public View options;

        @BindView(R.id.icon)
        public ImageView icon;

        private ExplorerPage explorerPage;

        public ExplorerPageViewHolder(View itemView) {
            super(itemView);
            ButterKnife.bind(this, itemView);
        }

        @Override
        public void bind(Object data, int position) {
            if (!(data instanceof ExplorerPage)) {
                return;
            }
            explorerPage = (ExplorerPage) data;
            name.setText(ExplorerViewHelper.getDisplayName((ExplorerPage) data));
            icon.setImageResource(ExplorerViewHelper.getIcon((ExplorerPage) data));
            options.setVisibility(data instanceof ExplorerSamplePage ? GONE : VISIBLE);
        }

        @OnClick(R.id.item)
        public void onItemClick() {
            enterDirectChildPage(explorerPage);
        }

        @OnClick(R.id.more)
        public void showOptionMenu() {
            setSelectedItem(explorerPage);
            PopupMenu popupMenu = new PopupMenu(getContext(), options);
            popupMenu.inflate(R.menu.menu_dir_options);
            popupMenu.setOnMenuItemClickListener(ExplorerViewKt.this);
            popupMenu.show();
        }
    }

    /**
     * 由 Kotlin 文件 {@code ExplorerViewKt.kt} 转换而来。
     */
    @SuppressLint("NonConstantResourceId")
    public class CategoryViewHolder extends BindableViewHolder<Object> {

        @BindView(R.id.title)
        public TextView title;

        @BindView(R.id.sort)
        public ImageView sort;

        @BindView(R.id.order)
        public ImageView sortOrder;

        @BindView(R.id.back)
        public ImageView goBack;

        @BindView(R.id.collapse)
        public ImageView arrow;

        private boolean isDir = false;

        public CategoryViewHolder(View itemView) {
            super(itemView);
            ButterKnife.bind(this, itemView);
        }

        @Override
        public void bind(Object isDirCategory, int position) {
            if (!(isDirCategory instanceof Boolean)) {
                return;
            }
            boolean isDirCategoryValue = (Boolean) isDirCategory;
            title.setText(isDirCategoryValue ? R.string.text_directory : R.string.text_file);
            isDir = isDirCategoryValue;
            if (isDirCategoryValue && canGoBack()) {
                goBack.setVisibility(VISIBLE);
            } else {
                goBack.setVisibility(GONE);
            }
            if (isDirCategoryValue) {
                arrow.setRotation(currentPageState.isDirsCollapsed() ? -90f : 0f);
                sortOrder.setImageResource(explorerItemList.isDirSortedAscending()
                        ? R.drawable.ic_ascending_order : R.drawable.ic_descending_order);
            } else {
                arrow.setRotation(currentPageState.isFilesCollapsed() ? -90f : 0f);
                sortOrder.setImageResource(explorerItemList.isFileSortedAscending()
                        ? R.drawable.ic_ascending_order : R.drawable.ic_descending_order);
            }
        }

        @OnClick(R.id.order)
        public void changeSortOrder() {
            if (isDir) {
                sortOrder.setImageResource(explorerItemList.isDirSortedAscending()
                        ? R.drawable.ic_ascending_order : R.drawable.ic_descending_order);
                explorerItemList.setDirSortedAscending(!explorerItemList.isDirSortedAscending());
                sort(explorerItemList.getDirSortType(), isDir);
            } else {
                sortOrder.setImageResource(explorerItemList.isFileSortedAscending()
                        ? R.drawable.ic_ascending_order : R.drawable.ic_descending_order);
                explorerItemList.setFileSortedAscending(!explorerItemList.isFileSortedAscending());
                sort(explorerItemList.getFileSortType(), isDir);
            }
        }

        @OnClick(R.id.sort)
        public void showSortOptions() {
            PopupMenu popupMenu = new PopupMenu(getContext(), sort);
            popupMenu.inflate(R.menu.menu_sort_options);
            popupMenu.setOnMenuItemClickListener(ExplorerViewKt.this);
            dirSortMenuShowing = isDir;
            popupMenu.show();
        }

        @OnClick(R.id.back)
        public void back() {
            if (canGoBack()) {
                goBack();
            }
        }

        @SuppressLint("NotifyDataSetChanged")
        @OnClick(R.id.title_container)
        public void collapseOrExpand() {
            if (isDir) {
                currentPageState.setDirsCollapsed(!currentPageState.isDirsCollapsed());
            } else {
                currentPageState.setFilesCollapsed(!currentPageState.isFilesCollapsed());
            }
            explorerAdapter.notifyDataSetChanged();
        }
    }

    /**
     * 由 Kotlin 文件 {@code ExplorerViewKt.kt} 转换而来。
     */
    private static class ExplorerPageState {

        private ExplorerPage currentPage = null;
        private boolean dirsCollapsed = false;
        private boolean filesCollapsed = false;
        private int scrollY = 0;

        ExplorerPageState() {
        }

        ExplorerPageState(ExplorerPage page) {
            currentPage = page;
        }

        public ExplorerPage getCurrentPage() {
            return currentPage;
        }

        public void setCurrentPage(ExplorerPage currentPage) {
            this.currentPage = currentPage;
        }

        public boolean isDirsCollapsed() {
            return dirsCollapsed;
        }

        public void setDirsCollapsed(boolean dirsCollapsed) {
            this.dirsCollapsed = dirsCollapsed;
        }

        public boolean isFilesCollapsed() {
            return filesCollapsed;
        }

        public void setFilesCollapsed(boolean filesCollapsed) {
            this.filesCollapsed = filesCollapsed;
        }

        public int getScrollY() {
            return scrollY;
        }

        public void setScrollY(int scrollY) {
            this.scrollY = scrollY;
        }
    }

    @Override
    public void onGlobalFocusChanged(View oldView, View newView) {
        newView.setOnKeyListener((v, keyCode, event) -> {
            Log.d("TAG", "dispatchKeyEvent: ");
            if (event.getKeyCode() == KeyEvent.KEYCODE_BACK && canGoBack()) {
                goBack();
                return true;
            }
            return false;
        });
    }

    /**
     * 由 Kotlin {@code companion object} 转换而来，保留 {@code ExplorerViewKt.Companion} 形态。
     */
    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static int getVIEW_TYPE_ITEM() {
            return VIEW_TYPE_ITEM;
        }

        public static int getVIEW_TYPE_PAGE() {
            return VIEW_TYPE_PAGE;
        }
    }

    public static final Companion Companion = new Companion();
}
