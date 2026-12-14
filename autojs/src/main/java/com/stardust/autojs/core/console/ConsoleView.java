package com.stardust.autojs.core.console;

import android.content.Context;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.stardust.autojs.R;
import com.stardust.enhancedfloaty.ResizableExpandableFloatyWindow;
import com.stardust.util.MapBuilder;
import com.stardust.util.SparseArrayEntries;
import com.stardust.util.ViewUtils;

import android.util.SparseArray;

import java.util.ArrayList;
import java.util.Map;

/**
 * Created by Stardust on 2017/5/2.
 * <p>
 * <p>
 * TODO: 优化为无锁形式
 */
public class ConsoleView extends FrameLayout implements ConsoleImpl.LogListener {

    public static final SparseArray<Integer> COLORS = new SparseArrayEntries<Integer>()
            .entry(Log.VERBOSE, -0x203f3f40)
            .entry(Log.DEBUG, -0x20000001)
            .entry(Log.INFO, -0x9b22e9)
            .entry(Log.WARN, -0xd69d01)
            .entry(Log.ERROR, -0x2b0000)
            .entry(Log.ASSERT, -0xacb2)
            .sparseArray();

    private static final Map<Integer, Integer> ATTRS = new MapBuilder<Integer, Integer>()
            .put(R.styleable.ConsoleView_color_verbose, Log.VERBOSE)
            .put(R.styleable.ConsoleView_color_debug, Log.DEBUG)
            .put(R.styleable.ConsoleView_color_info, Log.INFO)
            .put(R.styleable.ConsoleView_color_warn, Log.WARN)
            .put(R.styleable.ConsoleView_color_error, Log.ERROR)
            .put(R.styleable.ConsoleView_color_assert, Log.ASSERT)
            .build();

    private static final long REFRESH_INTERVAL = 100L;

    private final SparseArray<Integer> colors = COLORS.clone();

    private ConsoleImpl mConsole = null;
    private RecyclerView mLogListRecyclerView;
    private EditText mEditText;
    private Button submitButton;
    private ResizableExpandableFloatyWindow mWindow = null;
    private boolean mShouldStopRefresh = false;
    private final ArrayList<ConsoleImpl.LogEntry> mLogEntries = new ArrayList<>();
    private float mLogSize = -1f;

    public ConsoleView(Context context) {
        super(context);
        init(null);
    }

    public ConsoleView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(attrs);
    }

    public ConsoleView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(attrs);
    }

    public SparseArray<Integer> getColors() {
        return colors;
    }

    private void init(AttributeSet attrs) {
        inflate(getContext(), R.layout.console_view, this);
        if (attrs != null) {
            android.content.res.TypedArray typedArray =
                    getContext().obtainStyledAttributes(attrs, R.styleable.ConsoleView);
            for (Map.Entry<Integer, Integer> entry : ATTRS.entrySet()) {
                int styleable = entry.getKey();
                int logLevel = entry.getValue();
                colors.put(logLevel, typedArray.getColor(styleable, colors.get(logLevel)));
            }
            typedArray.recycle();
        }
        mLogListRecyclerView = findViewById(R.id.log_list);
        LinearLayoutManager manager = new LinearLayoutManager(getContext());
        mLogListRecyclerView.setLayoutManager(manager);
        mLogListRecyclerView.setAdapter(new Adapter());
        initEditText();
        initSubmitButton();
    }

    private void initSubmitButton() {
        submitButton = findViewById(R.id.submit);
        submitButton.setOnClickListener(v -> {
            CharSequence input = mEditText.getText();
            submitInput(input);
        });
    }

    private void submitInput(CharSequence input) {
        if (TextUtils.isEmpty(input)) {
            return;
        }
        if (mConsole.submitInput(input)) {
            mEditText.setText("");
        }
    }

    private void initEditText() {
        mEditText = findViewById(R.id.input);
        mEditText.setFocusableInTouchMode(true);
        LinearLayout mInputContainer = findViewById(R.id.input_container);
        View.OnClickListener listener = v -> {
            if (mWindow != null) {
                mWindow.requestWindowFocus();
                mEditText.requestFocus();
            }
        };
        mEditText.setOnClickListener(listener);
        mInputContainer.setOnClickListener(listener);
    }

    public void setConsole(ConsoleImpl console) {
        mConsole = console;
        console.setConsoleView(this);
    }

    @Override
    public void onNewLog(ConsoleImpl.LogEntry logEntry) {
    }

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        mShouldStopRefresh = false;
        postDelayed(new Runnable() {
            @Override
            public void run() {
                refreshLog();
                if (!mShouldStopRefresh) {
                    postDelayed(this, REFRESH_INTERVAL);
                }
            }
        }, REFRESH_INTERVAL);
    }

    @Override
    public void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        mShouldStopRefresh = true;
    }

    @Override
    public void onLogClear() {
        post(() -> {
            mLogEntries.clear();
            mLogListRecyclerView.getAdapter().notifyDataSetChanged();
        });
    }

    private void refreshLog() {
        if (mConsole == null) return;
        int oldSize = mLogEntries.size();
        ArrayList<ConsoleImpl.LogEntry> logEntries = mConsole.getAllLogs();
        synchronized (mConsole.getAllLogs()) {
            int size = logEntries.size();
            if (size == 0) {
                return;
            }
            if (oldSize >= size) {
                return;
            }
            if (oldSize == 0) {
                mLogEntries.addAll(logEntries);
            } else {
                for (int i = oldSize; i < size; i++) {
                    mLogEntries.add(logEntries.get(i));
                }
            }
            mLogListRecyclerView.getAdapter().notifyItemRangeInserted(oldSize, size - 1);
            mLogListRecyclerView.scrollToPosition(size - 1);
        }
    }

    public void setWindow(ResizableExpandableFloatyWindow window) {
        mWindow = window;
    }

    public void showEditText() {
        post(() -> {
            mEditText.setVisibility(VISIBLE);
            submitButton.setVisibility(VISIBLE);
            mWindow.requestWindowFocus();
            //mInputContainer.setVisibility(VISIBLE);
            mEditText.requestFocus();
        });
    }

    public void hideEditText() {
        post(() -> {
            mEditText.setVisibility(GONE);
            submitButton.setVisibility(GONE);
        });
    }

    public void setLogSize(int size) {
        mLogSize = (int) ViewUtils.spToPx(getContext(), (float) size);
    }

    private static class ViewHolder extends RecyclerView.ViewHolder {

        private final float logSize;
        private TextView textView;

        ViewHolder(View itemView, float logSize) {
            super(itemView);
            this.logSize = logSize;
            textView = (TextView) itemView;
        }

        void bindData(ConsoleImpl.LogEntry logEntry) {
            String text;
            if (logEntry.content.length() > 5000) {
                text = logEntry.content.toString().substring(0, 2000) + " ......<" + (logEntry.content.length() - 5000) + ">";
            } else {
                text = logEntry.content.toString();
            }
            textView.setText(text);
            if (logSize != -1f) {
                textView.setTextSize(TypedValue.COMPLEX_UNIT_PX, logSize);
            }
        }
    }

    private class Adapter extends RecyclerView.Adapter<ViewHolder> {

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            return new ViewHolder(
                    LayoutInflater.from(parent.getContext())
                            .inflate(R.layout.console_view_item, parent, false),
                    mLogSize
            );
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            ConsoleImpl.LogEntry logEntry = mLogEntries.get(position);
            holder.bindData(logEntry);
            holder.textView.setTextColor(colors.get(logEntry.level));
        }

        @Override
        public int getItemCount() {
            return mLogEntries.size();
        }
    }
}
