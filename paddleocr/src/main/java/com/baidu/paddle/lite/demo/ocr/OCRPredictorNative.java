package com.baidu.paddle.lite.demo.ocr;

import android.graphics.Bitmap;
import android.util.Log;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 由 Kotlin {@code open class OCRPredictorNative(config: Config)} 转换而来。
 * <p>
 * 原 companion object 按转换规约 §2 保留嵌套 {@code Companion} 并提供静态转发方法。
 */
public class OCRPredictorNative {

    private static final AtomicBoolean isSOLoaded = new AtomicBoolean();
    private static final ReentrantLock lock = new ReentrantLock();

    /**
     * 原 Kotlin {@code companion object}。
     */
    public static final class Companion {

        private Companion() {
        }

        public static void loadLibrary() {
            OCRPredictorNative.loadLibrary();
        }
    }

    public static final Companion Companion = new Companion();

    private Config config = null;
    private long nativePointer = 0;

    public OCRPredictorNative(Config config) {
        lock.lock();
        try {
            this.config = config;
            loadLibrary();
            nativePointer = init(
                    config.getDetModelFilename(),
                    config.getRecModelFilename(),
                    config.getClsModelFilename(),
                    config.getCpuThreadNum(),
                    config.getCpuPower()
            );
            Log.i("OCRPredictorNative", "load success " + nativePointer);
        } finally {
            lock.unlock();
        }
    }

    public ArrayList<OcrResultModel> runImage(
            float[] inputData,
            int width,
            int height,
            int channels,
            Bitmap originalImage
    ) {
        lock.lock();
        try {
            Log.i(
                    "OCRPredictorNative",
                    "begin to run image " + inputData.length + " " + width + " " + height
            );
            float[] dims = new float[]{1f, (float) channels, (float) height, (float) width};
            float[] rawResults = forward(nativePointer, inputData, dims, originalImage);
            return postprocess(rawResults);
        } finally {
            lock.unlock();
        }
    }

    public static class Config {

        private int cpuThreadNum = 0;
        private String cpuPower = null;
        private String detModelFilename = null;
        private String recModelFilename = null;
        private String clsModelFilename = null;

        public Config() {
        }

        public int getCpuThreadNum() {
            return cpuThreadNum;
        }

        public void setCpuThreadNum(int cpuThreadNum) {
            this.cpuThreadNum = cpuThreadNum;
        }

        public String getCpuPower() {
            return cpuPower;
        }

        public void setCpuPower(String cpuPower) {
            this.cpuPower = cpuPower;
        }

        public String getDetModelFilename() {
            return detModelFilename;
        }

        public void setDetModelFilename(String detModelFilename) {
            this.detModelFilename = detModelFilename;
        }

        public String getRecModelFilename() {
            return recModelFilename;
        }

        public void setRecModelFilename(String recModelFilename) {
            this.recModelFilename = recModelFilename;
        }

        public String getClsModelFilename() {
            return clsModelFilename;
        }

        public void setClsModelFilename(String clsModelFilename) {
            this.clsModelFilename = clsModelFilename;
        }
    }

    public void destroy() {
        if (nativePointer != 0L) {
            release(nativePointer);
            nativePointer = 0;
        }
    }

    protected native long init(
            String detModelPath,
            String recModelPath,
            String clsModelPath,
            int threadNum,
            String cpuMode
    );

    protected native float[] forward(
            long pointer,
            float[] buf,
            float[] ddims,
            Bitmap originalImage
    );

    protected native void release(long pointer);

    private ArrayList<OcrResultModel> postprocess(float[] raw) {
        ArrayList<OcrResultModel> results = new ArrayList<OcrResultModel>();
        int begin = 0;
        while (begin < raw.length) {
            int pointNum = Math.round(raw[begin]);
            int wordNum = Math.round(raw[begin + 1]);
            OcrResultModel model = parse(raw, begin + 2, pointNum, wordNum);
            begin += 2 + 1 + pointNum * 2 + wordNum;
            results.add(model);
        }
        return results;
    }

    private OcrResultModel parse(float[] raw, int begin, int pointNum, int wordNum) {
        int current = begin;
        OcrResultModel model = new OcrResultModel();
        model.setConfidence(raw[current]);
        current++;
        for (int i = 0; i < pointNum; i++) {
            model.addPoints(
                    Math.round(raw[current + i * 2]),
                    Math.round(raw[current + i * 2 + 1])
            );
        }
        current += pointNum * 2;
        for (int i = 0; i < wordNum; i++) {
            int index = Math.round(raw[current + i]);
            model.addWordIndex(index);
        }
        Log.i("OCRPredictorNative", "word finished " + wordNum);
        return model;
    }

    // 重写 finalize 确保对象被GC回收时native内存能被释放
    @Override
    protected void finalize() {
        destroy();
    }

    public static void loadLibrary() {
        if (!isSOLoaded.get() && isSOLoaded.compareAndSet(false, true)) {
            try {
                System.loadLibrary("Native");
            } catch (Throwable e) {
                throw new RuntimeException(
                        "Load libNative.so failed, please check it exists in apk file.", e
                );
            }
        }
    }
}
