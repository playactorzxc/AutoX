package com.stardust.autojs.runtime.api;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Bitmap.CompressFormat;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.os.Looper;
import android.util.Base64;
import android.view.Gravity;

import com.stardust.autojs.annotation.ScriptVariable;
import com.stardust.autojs.core.image.ColorFinder;
import com.stardust.autojs.core.image.ImageWrapper;
import com.stardust.autojs.core.image.TemplateMatching;
import com.stardust.autojs.core.image.capture.ScreenCapturer;
import com.stardust.autojs.core.image.capture.ScreenCaptureRequester;
import com.stardust.autojs.core.opencv.Mat;
import com.stardust.autojs.core.opencv.OpenCVHelper;
import com.stardust.autojs.core.ui.inflater.util.Drawables;
import com.stardust.autojs.runtime.ScriptRuntime;
import com.stardust.pio.UncheckedIOException;
import com.stardust.util.ScreenMetrics;

import org.opencv.core.Point;
import org.opencv.core.Rect;
import org.opencv.imgproc.Imgproc;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;

/**
 * Created by Stardust on 2017/5/20.
 */
public class Images {

    private final Context mContext;
    private final ScriptRuntime mScriptRuntime;
    private final ScreenCaptureRequester mScreenCaptureRequester;

    private final ScreenMetrics mScreenMetrics;

    private volatile boolean mOpenCvInitialized = false;

    private final ColorFinder colorFinder;

    public Images(Context mContext, ScriptRuntime mScriptRuntime,
                  ScreenCaptureRequester mScreenCaptureRequester) {
        this.mContext = mContext;
        this.mScriptRuntime = mScriptRuntime;
        this.mScreenCaptureRequester = mScreenCaptureRequester;
        this.mScreenMetrics = mScriptRuntime.getScreenMetrics();
        this.colorFinder = new ColorFinder(mScreenMetrics);
    }

    public ColorFinder getColorFinder() {
        return colorFinder;
    }

    public boolean requestScreenCapture(int orientation) {
        try {
            mScreenCaptureRequester.requestScreenCapture(mContext, orientation);
            captureScreen();
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    public void stopScreenCapturer() {
        mScreenCaptureRequester.recycle();
    }

    public synchronized ImageWrapper captureScreen() {
    ScreenCapturer screenCapture = mScreenCaptureRequester.getScreenCapture();
    if (screenCapture == null) {
        throw new SecurityException("No screen capture permission");
    }
    return screenCapture.captureImageWrapper();
}

    public boolean captureScreen(String path) {
        String rpath = mScriptRuntime.files.path(path);
        ImageWrapper image = captureScreen();
        image.saveTo(rpath);
        return true;
    }

    public ImageWrapper copy(ImageWrapper image) {
        return image.clone();
    }

    @SuppressWarnings("squid:S2095")
    public boolean save(ImageWrapper image, String path, String format, int quality)
            throws IOException {
        CompressFormat compressFormat = parseImageFormat(format);
        if (compressFormat == null) {
            throw new IllegalArgumentException("unknown format " + format);
        }
        Bitmap bitmap = image.getBitmap();
        try (FileOutputStream outputStream =
                     new FileOutputStream(mScriptRuntime.files.path(path))) {
            boolean compress = bitmap.compress(compressFormat, quality, outputStream);
            outputStream.flush();
            return compress;
        }
    }

    public ImageWrapper rotate(ImageWrapper img, float x, float y, float degree) {
        Matrix matrix = new Matrix();
        matrix.postRotate(degree, x, y);
        return ImageWrapper.ofBitmap(
                Bitmap.createBitmap(
                        img.getBitmap(),
                        0,
                        0,
                        img.getWidth(),
                        img.getHeight(),
                        matrix,
                        true
                )
        );
    }

    public ImageWrapper clip(ImageWrapper img, int x, int y, int w, int h) {
        return ImageWrapper.ofBitmap(Bitmap.createBitmap(img.getBitmap(), x, y, w, h));
    }

    public ImageWrapper read(String path) {
        Bitmap bitmap = BitmapFactory.decodeFile(mScriptRuntime.files.path(path));
        return ImageWrapper.ofBitmap(bitmap);
    }

    public ImageWrapper fromBase64(String data) {
        return ImageWrapper.ofBitmap(Drawables.loadBase64Data(data));
    }

    public String toBase64(ImageWrapper wrapper, String format, int quality) {
        return Base64.encodeToString(toBytes(wrapper, format, quality), Base64.NO_WRAP);
    }

    public byte[] toBytes(ImageWrapper wrapper, String format, int quality) {
        CompressFormat compressFormat = parseImageFormat(format);
        if (compressFormat == null) {
            throw new IllegalArgumentException("unknown format " + format);
        }
        Bitmap bitmap = wrapper.getBitmap();
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        bitmap.compress(compressFormat, quality, outputStream);
        return outputStream.toByteArray();
    }

    public ImageWrapper fromBytes(byte[] bytes) {
        return ImageWrapper.ofBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
    }

    private CompressFormat parseImageFormat(String format) {
        if ("png".equals(format)) return CompressFormat.PNG;
        if ("jpeg".equals(format) || "jpg".equals(format)) return CompressFormat.JPEG;
        if ("webp".equals(format)) return CompressFormat.WEBP;
        return null;
    }

    public ImageWrapper load(String src) {
        try {
            URL url = new URL(src);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setDoInput(true);
            connection.connect();
            InputStream input = connection.getInputStream();
            Bitmap bitmap = BitmapFactory.decodeStream(input);
            return ImageWrapper.ofBitmap(bitmap);
        } catch (IOException e) {
            return null;
        }
    }

    public void releaseScreenCapturer() {
        //mScreenCapturer?.release()
    }

    public Point findImage(ImageWrapper image, ImageWrapper template, float threshold, Rect rect) {
        return findImage(image, template, 0.7f, threshold, rect, TemplateMatching.MAX_LEVEL_AUTO);
    }

    public Point findImage(ImageWrapper image, ImageWrapper template, float threshold) {
        return findImage(image, template, 0.7f, threshold, null, TemplateMatching.MAX_LEVEL_AUTO);
    }

    public Point findImage(ImageWrapper image, ImageWrapper template) {
        return findImage(image, template, 0.7f, 0.9f, null, TemplateMatching.MAX_LEVEL_AUTO);
    }

    public Point findImage(ImageWrapper image, ImageWrapper template, float weakThreshold,
                           float threshold, Rect rect, int maxLevel) {
        initOpenCvIfNeeded();
        if (image == null) throw new NullPointerException("image = null");
        if (template == null) throw new NullPointerException("template = null");
        Mat src = image.getMat();
        if (rect != null) {
            src = new Mat(src, rect);
        }
        Point point = TemplateMatching.fastTemplateMatching(
                src, template.getMat(), TemplateMatching.MATCHING_METHOD_DEFAULT,
                weakThreshold, threshold, maxLevel
        );
        if (point != null) {
            if (rect != null) {
                point.x += rect.x;
                point.y += rect.y;
            }
            point.x = mScreenMetrics.scaleX((int) point.x);
            point.y = mScreenMetrics.scaleX((int) point.y);
        }
        if (src != image.getMat()) {
            OpenCVHelper.release(src);
        }
        return point;
    }

    public List<TemplateMatching.Match> matchTemplate(ImageWrapper image, ImageWrapper template,
                                                      float weakThreshold, float threshold,
                                                      Rect rect, int maxLevel, int limit) {
        initOpenCvIfNeeded();
        if (image == null) throw new NullPointerException("image = null");
        if (template == null) throw new NullPointerException("template = null");
        Mat src = image.getMat();
        if (rect != null) {
            src = new Mat(src, rect);
        }
        List<TemplateMatching.Match> result = TemplateMatching.fastTemplateMatching(
                src, template.getMat(), Imgproc.TM_CCOEFF_NORMED,
                weakThreshold, threshold, maxLevel, limit
        );
        for (TemplateMatching.Match match : result) {
            Point point = match.point;
            if (rect != null) {
                point.x += rect.x;
                point.y += rect.y;
            }
            point.x = mScreenMetrics.scaleX((int) point.x);
            point.y = mScreenMetrics.scaleX((int) point.y);
        }
        if (src != image.getMat()) {
            OpenCVHelper.release(src);
        }
        return result;
    }

    public Mat newMat() {
        return new Mat();
    }

    public Mat newMat(Mat mat, Rect roi) {
        return new Mat(mat, roi);
    }

    public void initOpenCvIfNeeded() {
        if (mOpenCvInitialized || OpenCVHelper.isInitialized()) {
            return;
        }
        Activity currentActivity = mScriptRuntime.app.getCurrentActivity();
        final Context context = currentActivity != null ? currentActivity : mContext;
        mScriptRuntime.console.info("opencv initializing");
        if (Looper.myLooper() == Looper.getMainLooper()) {
            OpenCVHelper.initIfNeeded(context, () -> {
                mOpenCvInitialized = true;
                mScriptRuntime.console.info("opencv initialized");
            });
        } else {
            final CountDownLatch latch = new CountDownLatch(1);
            new Thread(() -> OpenCVHelper.initIfNeeded(context, latch::countDown)).start();
            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            }
            mOpenCvInitialized = true;
            mScriptRuntime.console.info("opencv initialized");
        }
    }

    public int pixel(ImageWrapper image, int x, int y) {
        if (image == null) {
            throw new NullPointerException("image = null");
        }
        return image.pixel(x, y);
    }

    public ImageWrapper concat(ImageWrapper img1, ImageWrapper img2, int direction) {
        if (!Arrays.asList(Gravity.LEFT, Gravity.RIGHT, Gravity.TOP, Gravity.BOTTOM)
                .contains(direction)) {
            throw new IllegalArgumentException("unknown direction " + direction);
        }
        ImageWrapper a = img1;
        ImageWrapper b = img2;
        int width;
        int height;
        if (direction == Gravity.LEFT || direction == Gravity.TOP) {
            ImageWrapper tmp = a;
            a = b;
            b = tmp;
        }
        if (direction == Gravity.LEFT || direction == Gravity.RIGHT) {
            width = a.getWidth() + b.getWidth();
            height = Math.max(a.getHeight(), b.getHeight());
        } else {
            width = Math.max(a.getWidth(), b.getHeight());
            height = a.getHeight() + b.getHeight();
        }
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint();
        if (direction == Gravity.LEFT || direction == Gravity.RIGHT) {
            canvas.drawBitmap(a.getBitmap(), 0f, ((height - a.getHeight()) / 2), paint);
            canvas.drawBitmap(
                    b.getBitmap(),
                    a.getWidth(),
                    ((height - b.getHeight()) / 2),
                    paint
            );
        } else {
            canvas.drawBitmap(a.getBitmap(), ((width - a.getWidth()) / 2), 0f, paint);
            canvas.drawBitmap(
                    b.getBitmap(),
                    ((width - b.getWidth()) / 2),
                    a.getHeight(),
                    paint
            );
        }
        return ImageWrapper.ofBitmap(bitmap);
    }

    public void saveBitmap(Bitmap bitmap, String path) {
        try {
            bitmap.compress(CompressFormat.PNG, 100, new FileOutputStream(path));
        } catch (FileNotFoundException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Bitmap scaleBitmap(Bitmap origin, int newWidth, int newHeight) {
        if (origin == null) {
            return null;
        }
        int height = origin.getHeight();
        int width = origin.getWidth();
        float scaleWidth = (float) newWidth / width;
        float scaleHeight = (float) newHeight / height;
        Matrix matrix = new Matrix();
        matrix.postScale(scaleWidth, scaleHeight);
        return Bitmap.createBitmap(origin, 0, 0, width, height, matrix, false);
    }
}
