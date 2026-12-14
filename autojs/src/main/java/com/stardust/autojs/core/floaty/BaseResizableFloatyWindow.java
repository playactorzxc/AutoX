package com.stardust.autojs.core.floaty;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;

import com.stardust.autojs.R;
import com.stardust.enhancedfloaty.FloatyService;
import com.stardust.enhancedfloaty.FloatyWindow;
import com.stardust.enhancedfloaty.ResizableFloaty;
import com.stardust.enhancedfloaty.ResizableFloatyWindow;
import com.stardust.enhancedfloaty.WindowBridge;
import com.stardust.enhancedfloaty.gesture.DragGesture;
import com.stardust.enhancedfloaty.gesture.ResizeGesture;
import com.stardust.enhancedfloaty.util.WindowTypeCompat;

public class BaseResizableFloatyWindow extends FloatyWindow {

    public interface ViewSupplier {
        View inflate(Context context, ViewGroup parent);
    }

    private View rootView;
    private View mResizer = null;
    private View mMoveCursor = null;
    private final MyFloaty mFloaty;
    private View mCloseButton = null;
    private final int mOffset;

    public BaseResizableFloatyWindow(Context context, ViewSupplier viewSupplier) {
        mFloaty = new MyFloaty(context, viewSupplier);
        mOffset = context.getResources().getDimensionPixelSize(R.dimen.floaty_window_offset);
        WindowManager.LayoutParams layoutParams = createWindowLayoutParams();
        ViewGroup windowView =
                (ViewGroup) View.inflate(context, com.stardust.lib.R.layout.ef_floaty_container, null);
        rootView = mFloaty.createView();
        mResizer = mFloaty.getResizerView(rootView);
        mMoveCursor = mFloaty.getMoveCursorView(rootView);
        ViewGroup.LayoutParams params = new ViewGroup.LayoutParams(-2, -2);
        windowView.addView(rootView, params);
        windowView.setFocusableInTouchMode(true);
        mCloseButton = windowView.findViewById(R.id.close);
        super.setWindowLayoutParams(layoutParams);
        super.setWindowView(windowView);
        super.setWindowManager((WindowManager) context.getSystemService(FloatyService.WINDOW_SERVICE));
        super.setWindowBridge(super.onCreateWindowBridge(layoutParams));
    }

    public View getRootView() {
        return rootView;
    }

    @SuppressLint("WrongConstant")
    private WindowManager.LayoutParams createWindowLayoutParams() {
        WindowManager.LayoutParams layoutParams =
                new WindowManager.LayoutParams(-2, -2, WindowTypeCompat.getPhoneWindowType(), 520, -3);
        layoutParams.gravity = 8388659;
        return layoutParams;
    }

    @Override
    protected void onViewCreated(View view) {
        super.onViewCreated(view);
        initGesture();
    }

    @Override
    protected WindowManager.LayoutParams onCreateWindowLayoutParams() {
        return super.getWindowLayoutParams();
    }

    @Override
    protected WindowBridge onCreateWindowBridge(WindowManager.LayoutParams params) {
        return new WindowBridge.DefaultImpl(params, getWindowManager(), getWindowView()) {
            @Override
            public int getX() {
                return super.getX() + mOffset;
            }

            @Override
            public int getY() {
                return super.getY() + mOffset;
            }

            @Override
            public void updatePosition(int x, int y) {
                super.updatePosition(x - mOffset, y - mOffset);
            }
        };
    }

    public void setOnCloseButtonClickListener(View.OnClickListener listener) {
        mCloseButton.setOnClickListener(listener);
    }

    private void initGesture() {
        if (mResizer != null) {
            ResizeGesture.enableResize(mResizer, rootView, getWindowBridge());
        }
        if (mMoveCursor != null) {
            DragGesture gesture = new DragGesture(
                    getWindowBridge(),
                    mMoveCursor
            );
            gesture.setPressedAlpha(1.0f);
        }
    }

    public boolean isAdjustEnabled() {
        return mMoveCursor.getVisibility() == View.VISIBLE;
    }

    public void setAdjustEnabled(boolean enabled) {
        if (!enabled) {
            mMoveCursor.setVisibility(View.GONE);
            mResizer.setVisibility(View.GONE);
            mCloseButton.setVisibility(View.GONE);
        } else {
            mMoveCursor.setVisibility(View.VISIBLE);
            mResizer.setVisibility(View.VISIBLE);
            mCloseButton.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected View onCreateView(FloatyService floatyService) {
        return super.getWindowView();
    }

    public void disableWindowFocus() {
        WindowManager.LayoutParams windowLayoutParams = getWindowLayoutParams();
        windowLayoutParams.flags =
                windowLayoutParams.flags | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        updateWindowLayoutParams(windowLayoutParams);
    }

    public void requestWindowFocus() {
        WindowManager.LayoutParams windowLayoutParams = getWindowLayoutParams();
        windowLayoutParams.flags =
                windowLayoutParams.flags & ~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        updateWindowLayoutParams(windowLayoutParams);
        getWindowView().requestLayout();
    }

    private static class MyFloaty implements ResizableFloaty {

        private View mRootView;

        MyFloaty(Context mContext, ViewSupplier mContentViewSupplier) {
            mRootView = View.inflate(mContext, R.layout.floaty_window, null);
            FrameLayout container = mRootView.findViewById(R.id.container);
            mContentViewSupplier.inflate(mContext, container);
        }

        View createView() {
            return mRootView;
        }

        @Override
        public View inflateView(FloatyService floatyService, ResizableFloatyWindow resizableFloatyWindow) {
            return mRootView;
        }

        @Override
        public View getResizerView(View view) {
            return view.findViewById(R.id.resizer);
        }

        @Override
        public View getMoveCursorView(View view) {
            return view.findViewById(R.id.move_cursor);
        }
    }
}
