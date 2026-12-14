package com.stardust.autojs.runtime.api;

import android.content.Context;

import com.baidu.paddle.lite.demo.ocr.OcrResult;
import com.baidu.paddle.lite.demo.ocr.Predictor;
import com.stardust.app.GlobalAppContext;
import com.stardust.autojs.core.image.ImageWrapper;

import java.util.Collections;
import java.util.List;

/**
 * Created by Stardust on 2017/5/20.
 */
public class Paddle {

    private final Predictor predictor = new Predictor();
    private final int availableProcessors = Runtime.getRuntime().availableProcessors();

    private void initOcr(Context context, int cpuThreadNum, boolean useSlim) {
        predictor.initOcr(context, cpuThreadNum, useSlim);
    }

    private boolean initOcr(Context context, String myModelPath) {
        return predictor.init(context, myModelPath);
    }

    public List<OcrResult> ocr(ImageWrapper image, int cpuThreadNum, boolean useSlim) {
        android.graphics.Bitmap bitmap = image.getBitmap();
        if (bitmap == null || bitmap.isRecycled()) {
            return Collections.emptyList();
        }
        if (!predictor.isLoaded()) {
            initOcr(GlobalAppContext.get(), cpuThreadNum, useSlim);
        }
        return predictor.runOcr(bitmap, cpuThreadNum);
    }

    public List<OcrResult> ocr(ImageWrapper image, int cpuThreadNum) {
        return ocr(image, cpuThreadNum, true);
    }

    public List<OcrResult> ocr(ImageWrapper image) {
        return ocr(image, availableProcessors, true);
    }

    public List<OcrResult> ocr(ImageWrapper image, int cpuThreadNum, String myModelPath) {

        android.graphics.Bitmap bitmap = image.getBitmap();
        if (bitmap == null || bitmap.isRecycled()) {
            return Collections.emptyList();
        }
        if (!predictor.isLoaded()) {
            initOcr(GlobalAppContext.get(), myModelPath);
        }
        return predictor.runOcr(bitmap, cpuThreadNum);
    }

    public List<OcrResult> ocr(ImageWrapper image, boolean useSlim) {
        return ocr(image, availableProcessors, useSlim);
    }

    public List<OcrResult> ocr(ImageWrapper image, String myModelPath) {
        return ocr(image, availableProcessors, myModelPath);
    }
}
