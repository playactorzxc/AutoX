package com.stardust.autojs.core.floaty;

import android.content.Context;
import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

import com.stardust.autojs.R;
import com.stardust.enhancedfloaty.FloatyService;
import com.stardust.enhancedfloaty.FloatyWindow;
import com.stardust.enhancedfloaty.util.WindowTypeCompat;

public class RawWindow extends FloatyWindow {

    public interface RawFloaty {
        View inflateWindowView(Context context, ViewGroup parent);
    }

    private final RawFloaty mRawFloaty;
    private View mContentView;

    public RawWindow(RawFloaty rawFloaty, Context context) {
        this.mRawFloaty = rawFloaty;
        //使悬浮窗在初始化阶段创建好view和LayoutParams
        ViewGroup windowView = (ViewGroup) View.inflate(context, R.layout.raw_window, null);
        mContentView = mRawFloaty.inflateWindowView(context, windowView);
        WindowManager.LayoutParams mWindowLayoutParams = createWindowLayoutParams();
        super.setWindowView(windowView);
        super.setWindowManager((WindowManager) context.getSystemService(FloatyService.WINDOW_SERVICE));
        super.setWindowLayoutParams(mWindowLayoutParams);
        super.setWindowBridge(super.onCreateWindowBridge(mWindowLayoutParams));
        System.out.println(super.getWindowManager());
    }

    @Override
    protected View onCreateView(FloatyService floatyService) {
        return super.getWindowView();
    }

    public View getContentView() {
        return mContentView;
    }

    private WindowManager.LayoutParams createWindowLayoutParams() {
        int flags = (WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_FULLSCREEN
                | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        flags = flags | WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS;
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowTypeCompat.getWindowType(),
                flags,
                PixelFormat.TRANSLUCENT
        );
        layoutParams.gravity = Gravity.TOP | Gravity.START;
        return layoutParams;
    }

    @Override
    protected WindowManager.LayoutParams onCreateWindowLayoutParams() {
        return super.getWindowLayoutParams();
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
        super.getWindowView().requestLayout();
    }

    public void setTouchable(boolean touchable) {
        WindowManager.LayoutParams windowLayoutParams = getWindowLayoutParams();
        if (touchable) {
            windowLayoutParams.flags =
                    windowLayoutParams.flags & ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        } else {
            windowLayoutParams.flags =
                    windowLayoutParams.flags | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        }
        updateWindowLayoutParams(windowLayoutParams);
    }
}
