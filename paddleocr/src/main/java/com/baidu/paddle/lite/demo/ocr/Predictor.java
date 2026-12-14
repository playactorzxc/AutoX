package com.baidu.paddle.lite.demo.ocr;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;
import android.graphics.Rect;
import android.util.Base64;
import android.util.Log;
import android.webkit.JavascriptInterface;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Vector;

/**
 * 由 Kotlin {@code open class Predictor} 转换而来。
 * <p>
 * 原 companion object 按转换规约 §2 保留嵌套 {@code Companion} 并提供静态转发方法。
 */
public class Predictor {

    private static final String TAG = "Predictor";

    /**
     * 原 Kotlin {@code companion object}（仅含 private val TAG）。
     */
    public static final class Companion {

        private Companion() {
        }
    }

    public static final Companion Companion = new Companion();

    private boolean isLoaded = false;
    private boolean useSlim = true;
    private int warmupIterNum = 1;
    private int inferIterNum = 1;
    private int cpuThreadNum = 1;
    private String cpuPowerMode = "LITE_POWER_HIGH";
    private String modelPath = "";
    private String modelName = "";
    private float inferenceTime = 0f;

    private volatile String outputResult = "";

    private float preprocessTime = 0f;
    private boolean initSuccess = false;

    protected OCRPredictorNative mPaddlePredictorNative = null;
    protected OCRPredictorNative paddlePredictor = null;

    // Only for object detection
    protected Vector<String> wordLabels = new Vector<String>();
    protected String inputColorFormat = "BGR";
    protected long[] inputShape = new long[]{1, 3, 960};
    protected float[] inputMean = new float[]{0.485f, 0.456f, 0.406f};
    protected float[] inputStd = new float[]{0.229f, 0.224f, 0.225f};
    protected float scoreThreshold = 0.1f;

    private Bitmap inputImage = null;
    private Bitmap outputImage = null;

    protected float postProcessTime = 0f;
    private int retryTime = 1;

    public boolean init(Context appCtx, String modelPath) {
        return init(appCtx, modelPath, "labels/ppocr_keys_v1.txt");
    }

    public boolean init(Context appCtx, String modelPath, String labelPath) {
        if (!isLoaded) {
            loadModel(appCtx, modelPath, cpuThreadNum, cpuPowerMode);
            loadLabel(appCtx, labelPath);
            isLoaded = true;
        }
        Log.i(TAG, "PaddleOCR modelLoaded: " + isLoaded);
        return isLoaded;
    }

    public boolean init(Context appCtx, boolean useSlim) {
        if (!isLoaded || this.useSlim != useSlim) {
            loadLabel(appCtx, "labels/ppocr_keys_v1.txt");
            if (useSlim) {
                loadModel(appCtx, "models/ocr_v2_for_cpu(slim)", 4, "LITE_POWER_HIGH");
            } else {
                loadModel(appCtx, "models/ocr_v2_for_cpu", 4, "LITE_POWER_HIGH");
            }
        }
        isLoaded = true;
        this.useSlim = useSlim;
        Log.i(TAG, "isLoaded: " + isLoaded);
        return isLoaded;
    }

    public boolean init(
            Context appCtx,
            String modelPath,
            String labelPath,
            int cpuThreadNum,
            String cpuPowerMode,
            String inputColorFormat,
            long[] inputShape,
            float[] inputMean,
            float[] inputStd,
            float scoreThreshold
    ) {
        if (inputShape.length != 3) {
            Log.e(TAG, "Size of input shape should be: 3");
            return false;
        }
        if (inputMean.length != inputShape[1]) {
            Log.e(
                    TAG, "Size of input mean should be: " + Long.toString(
                            inputShape[1]
                    )
            );
            return false;
        }
        if (inputStd.length != inputShape[1]) {
            Log.e(
                    TAG, "Size of input std should be: " + Long.toString(
                            inputShape[1]
                    )
            );
            return false;
        }
        if (inputShape[0] != 1L) {
            Log.e(
                    TAG,
                    "Only one batch is supported in the image classification demo, you can use any batch size in " +
                            "your Apps!"
            );
            return false;
        }
        if (inputShape[1] != 1L && inputShape[1] != 3L) {
            Log.e(
                    TAG,
                    "Only one/three channels are supported in the image classification demo, you can use any " +
                            "channel size in your Apps!"
            );
            return false;
        }
        if (!inputColorFormat.equalsIgnoreCase("BGR")) {
            Log.e(TAG, "Only  BGR color format is supported.");
            return false;
        }
        boolean modelLoaded = init(appCtx, modelPath, labelPath);
        if (!modelLoaded) {
            return false;
        }
        this.inputColorFormat = inputColorFormat;
        this.inputShape = inputShape;
        this.inputMean = inputMean;
        this.inputStd = inputStd;
        this.scoreThreshold = scoreThreshold;
        return true;
    }

    protected boolean loadModel(
            Context appCtx,
            String modelPath,
            int cpuThreadNum,
            String cpuPowerMode
    ) {
        // Release model if exists
        releaseModel();

        // Load model
        if (modelPath.isEmpty()) {
            Log.i(TAG, "modelPath.isEmpty() ");
            return false;
        }
        String realPath = modelPath;
        if (!modelPath.substring(0, 1).equals("/")) {
            // Read model files from custom path if the first character of mode path is '/'
            // otherwise copy model to cache from assets
            realPath = appCtx.getCacheDir().toString() + "/" + modelPath;
            Log.i(TAG, "realPath.isEmpty() " + realPath);
            Utils.INSTANCE.copyDirectoryFromAssets(appCtx, modelPath, realPath);
        }
        if (realPath.isEmpty()) {
            Log.i(TAG, "realPath.isEmpty() ");
            return false;
        }
        OCRPredictorNative.Config config = new OCRPredictorNative.Config();
        config.setCpuThreadNum(cpuThreadNum);
        config.setDetModelFilename(realPath + File.separator + "ch_ppocr_mobile_v2.0_det_opt.nb");
        config.setRecModelFilename(realPath + File.separator + "ch_ppocr_mobile_v2.0_rec_opt.nb");
        config.setClsModelFilename(realPath + File.separator + "ch_ppocr_mobile_v2.0_cls_opt.nb");
        Log.i(
                "Predictor",
                "model path" + config.getDetModelFilename() + " ; " + config.getRecModelFilename() + ";" + config.getClsModelFilename()
        );
        config.setCpuPower(cpuPowerMode);
        paddlePredictor = new OCRPredictorNative(config);
        this.cpuThreadNum = cpuThreadNum;
        this.cpuPowerMode = cpuPowerMode;
        this.modelPath = realPath;
        modelName = realPath.substring(realPath.lastIndexOf("/") + 1);
        mPaddlePredictorNative = new OCRPredictorNative(config);
        Log.i(TAG, "realPath " + realPath);
        return true;
    }

    @JavascriptInterface
    public void release() {
        if (mPaddlePredictorNative != null) {
            mPaddlePredictorNative.destroy();
            mPaddlePredictorNative = null;
        }
        isLoaded = false;
    }

    public void releaseModel() {
        if (paddlePredictor != null) {
            paddlePredictor.destroy();
            paddlePredictor = null;
        }
        isLoaded = false;
        cpuThreadNum = 4;
        cpuPowerMode = "LITE_POWER_HIGH";
        modelPath = "";
        modelName = "";
    }

    protected boolean loadLabel(Context appCtx, String labelPath) {
        wordLabels.clear();
        wordLabels.add("black");
        // Load word labels from file
        try {
            java.io.InputStream assetsInputStream = appCtx.getAssets().open(labelPath);
            int available = assetsInputStream.available();
            byte[] lines = new byte[available];
            assetsInputStream.read(lines);
            assetsInputStream.close();
            String words = new String(lines);
            String[] contents = words.split("\n", -1);
            for (String content : contents) {
                wordLabels.add(content);
            }
            Log.i(TAG, "Word label size: " + wordLabels.size());
        } catch (Exception e) {
            Log.e(TAG, e.getMessage());
            return false;
        }
        return true;
    }

    public boolean isModelLoaded() {
        return mPaddlePredictorNative != null && isLoaded;
    }

    public float postProcessTime() {
        return postProcessTime;
    }

    protected float getPostProcessTime() {
        return postProcessTime;
    }

    protected void setPostProcessTime(float postProcessTime) {
        this.postProcessTime = postProcessTime;
    }

    private ArrayList<OcrResultModel> postProcess(ArrayList<OcrResultModel> results) {
        for (OcrResultModel r : results) {
            StringBuilder word = new StringBuilder();
            for (int index : r.getWordIndex()) {
                if (index >= 0 && index < wordLabels.size()) {
                    word.append(wordLabels.get(index));
                } else {
                    Log.e(TAG, "Word index is not in label list:" + index);
                    word.append("×");
                }
            }
            r.setLabel(word.toString());
        }
        return results;
    }

    public boolean runModel() {
        if (inputImage == null || !isModelLoaded()) {
            return false;
        }

        // Pre-process image, and feed input tensor with pre-processed data
        Bitmap scaleImage = Utils.INSTANCE.resizeWithStep(
                inputImage, (int) inputShape[2], 32
        );
        Date start = new Date();
        int channels = (int) inputShape[1];
        int width = scaleImage.getWidth();
        int height = scaleImage.getHeight();
        float[] inputData = new float[channels * width * height];
        switch (channels) {
            case 3: {
                int[] channelIdx;
                if (inputColorFormat.equalsIgnoreCase("RGB")) {
                    channelIdx = new int[]{0, 1, 2};
                } else if (inputColorFormat.equalsIgnoreCase("BGR")) {
                    channelIdx = new int[]{2, 1, 0};
                } else {
                    Log.i(
                            TAG,
                            "Unknown color format " + inputColorFormat + ", only RGB and BGR color format is " +
                                    "supported!"
                    );
                    return false;
                }
                int[] channelStride = new int[]{width * height, width * height * 2};
                int[] pixels = new int[width * height];
                scaleImage.getPixels(
                        pixels,
                        0,
                        scaleImage.getWidth(),
                        0,
                        0,
                        scaleImage.getWidth(),
                        scaleImage.getHeight()
                );
                for (int i = 0; i < pixels.length; i++) {
                    int color = pixels[i];
                    float[] rgb = new float[]{
                            Color.red(color) / 255.0f, Color.green(color) / 255.0f,
                            Color.blue(color) / 255.0f
                    };
                    inputData[i] = (rgb[channelIdx[0]] - inputMean[0]) / inputStd[0];
                    inputData[i + channelStride[0]] =
                            (rgb[channelIdx[1]] - inputMean[1]) / inputStd[1];
                    inputData[i + channelStride[1]] =
                            (rgb[channelIdx[2]] - inputMean[2]) / inputStd[2];
                }
                break;
            }
            case 1: {
                int[] pixels = new int[width * height];
                scaleImage.getPixels(
                        pixels,
                        0,
                        scaleImage.getWidth(),
                        0,
                        0,
                        scaleImage.getWidth(),
                        scaleImage.getHeight()
                );
                for (int i = 0; i < pixels.length; i++) {
                    int color = pixels[i];
                    float gray =
                            (Color.red(color) + Color.green(color) + Color.blue(color)) / 3.0f / 255.0f;
                    inputData[i] = (gray - inputMean[0]) / inputStd[0];
                }
                break;
            }
            default: {
                Log.i(
                        TAG,
                        "Unsupported channel size " + Integer.toString(channels) + ",  only channel 1 and 3 is " +
                                "supported!"
                );
                return false;
            }
        }
        Log.i(
                TAG,
                "pixels " + inputData[0] + " " + inputData[1] + " " + inputData[2] + " " + inputData[3]
                        + " " + inputData[inputData.length / 2] + " " + inputData[inputData.length / 2 + 1] + " " + inputData[inputData.length - 2] + " " + inputData[inputData.length - 1]
        );
        Date end = new Date();
        preprocessTime = (end.getTime() - start.getTime());

        // Warm up
        for (int i = 0; i < warmupIterNum; i++) {
            paddlePredictor.runImage(inputData, width, height, channels, inputImage);
        }
        warmupIterNum = 0; // do not need warm
        // Run inference
        start = new Date();
        ArrayList<OcrResultModel> results = paddlePredictor.runImage(inputData, width, height, channels, inputImage);
        end = new Date();
        inferenceTime = (end.getTime() - start.getTime()) / inferIterNum;
        results = postProcess(results);
        Log.i(
                TAG, "[stat] Preprocess Time: " + preprocessTime
                        + " ; Inference Time: " + inferenceTime + " ;Box Size " + results.size()
        );
        drawResults(results);
        return true;
    }

    public boolean isLoaded() {
        return paddlePredictor != null && isLoaded;
    }

    private void drawResults(ArrayList<OcrResultModel> results) {
        StringBuffer outputResultSb = new StringBuffer("");
        for (int i = 0; i < results.size(); i++) {
            OcrResultModel result = results.get(i);
            StringBuilder sb = new StringBuilder("");
            sb.append(result.getLabel());
            sb.append(" ").append(result.getConfidence());
            sb.append("; Points: ");
            for (Point p : result.getPoints()) {
                sb.append("(").append(p.x).append(",").append(p.y).append(") ");
            }
            Log.i(TAG, sb.toString()); // show LOG in Logcat panel
            outputResultSb.append(i + 1).append(": ").append(result.getLabel()).append("\n");
        }
        outputResult = outputResultSb.toString();
        outputImage = inputImage;
        Canvas canvas = new Canvas(outputImage);
        Paint paintFillAlpha = new Paint();
        paintFillAlpha.setStyle(Paint.Style.FILL);
        paintFillAlpha.setColor(Color.parseColor("#3B85F5"));
        paintFillAlpha.setAlpha(50);
        Paint paint = new Paint();
        paint.setColor(Color.parseColor("#3B85F5"));
        paint.setStrokeWidth(5f);
        paint.setStyle(Paint.Style.STROKE);
        for (OcrResultModel result : results) {
            Path path = new Path();
            List<Point> points = result.getPoints();
            path.moveTo(points.get(0).x, points.get(0).y);
            for (int i = points.size() - 1; i >= 0; i--) {
                Point p = points.get(i);
                path.lineTo(p.x, p.y);
            }
            canvas.drawPath(path, paint);
            canvas.drawPath(path, paintFillAlpha);
        }
    }

    @JavascriptInterface
    public void initOcr(Context appCtx, int cpuThreadNum, boolean useSlim) {
        loadLabel(appCtx, "labels/ppocr_keys_v1.txt");
        if (!isLoaded() || this.useSlim != useSlim) {
            if (useSlim) {
                loadModel(appCtx, "models/ocr_v2_for_cpu(slim)", cpuThreadNum, "LITE_POWER_HIGH");
            } else {
                loadModel(appCtx, "models/ocr_v2_for_cpu", cpuThreadNum, "LITE_POWER_HIGH");
            }
        }
        this.useSlim = useSlim;
        Log.i(TAG, "initSuccess: " + initSuccess);
    }

    @JavascriptInterface
    public boolean initOcr(Context appCtx, int cpuThreadNum, String myModelPath) {
        int retryTime = 0;
        while (retryTime < 3 && (!isLoaded || !checkInitSuccess())) {
            Utils.INSTANCE.copyDirectoryFromAssets(
                    appCtx,
                    "models/ocr_v2_for_cpu(slim)",
                    appCtx.getExternalFilesDir(null).getParent() + File.separator + "models/ocr_v2_for_cpu"
            );
            loadLabel(appCtx, "labels/ppocr_keys_v1.txt");
            if (!isLoaded()) {
                loadModel(appCtx, myModelPath, cpuThreadNum, "LITE_POWER_HIGH");
            }
            isLoaded = true;
            ++retryTime;
        }
        Log.i(TAG, "第" + retryTime + "次初始化校验是否成功: " + initSuccess);
        return initSuccess;
    }

    //    public synchronized List<OcrResult> runOcr(Bitmap inputImage0, int cpuThreadNum) {
    //        AtomicReference<List<OcrResult>> resultList = new AtomicReference<>(Collections.emptyList());
    //        if (Looper.getMainLooper() == Looper.myLooper()) {
    //            new Thread(() -> {
    //                resultList.set(ocr(inputImage0, cpuThreadNum));
    //            }).start();
    //        } else {
    //            resultList.set(ocr(inputImage0, cpuThreadNum));
    //        }
    //        return resultList.get();
    //    }
    public List<OcrResult> transformData(List<OcrResultModel> ocrResultModelList) {
        if (ocrResultModelList == null) {
            return Collections.emptyList();
        }
        List<OcrResult> wordsResult = new ArrayList<OcrResult>();
        for (OcrResultModel model : ocrResultModelList) {
            List<Point> pointList = model.getPoints();
            if (pointList.isEmpty()) {
                continue;
            }
            Point firstPoint = pointList.get(0);
            int left = firstPoint.x;
            int top = firstPoint.y;
            int right = firstPoint.x;
            int bottom = firstPoint.y;
            for (Point p : pointList) {
                if (p.x < left) {
                    left = p.x;
                }
                if (p.x > right) {
                    right = p.x;
                }
                if (p.y < top) {
                    top = p.y;
                }
                if (p.y > bottom) {
                    bottom = p.y;
                }
            }
            OcrResult ocrResult = new OcrResult(
                    model.getConfidence(),
                    preprocessTime,
                    inferenceTime,
                    Utils.trimSpaces(model.getLabel()).replace("\r", ""),
                    new Rect(left, top, right, bottom)
            );
            wordsResult.add(ocrResult);
        }
        Collections.sort(wordsResult);
        return wordsResult;
    }

    @JavascriptInterface
    public boolean checkInitSuccess() {
        if (initSuccess) {
            return true;
        }
        String checkImgBase64 = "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";
        byte[] decoded = Base64.decode(checkImgBase64, Base64.DEFAULT);
        Bitmap checkingBitmap = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
        List<OcrResult> checkingResults = runOcr(checkingBitmap, 4);
        StringBuilder sb = new StringBuilder();
        for (OcrResult result : checkingResults) {
            sb.append(result.component4());
        }
        initSuccess = sb.toString().contains("测") || sb.toString().contains("试");
        Log.i(TAG, "第" + retryTime + "次校验\t" + "结果: " + sb.toString() + "\t是否成功: " + initSuccess);
        return initSuccess || retryTime++ >= 5;
    }

    @JavascriptInterface
    public List<OcrResult> runOcr(Bitmap inputImage, int cpuThreadNum) {
        ArrayList<OcrResultModel> resultList;
        this.cpuThreadNum = cpuThreadNum;
        if (inputImage == null) {
            return Collections.emptyList();
        }
        // Pre-process image, and feed input tensor with pre-processed data
        Bitmap scaleImage = Utils.INSTANCE.resizeWithStep(
                inputImage, (int) inputShape[2], 32
        );
        Date start = new Date();
        int channels = (int) inputShape[1];
        int width = scaleImage.getWidth();
        int height = scaleImage.getHeight();
        float[] inputData = new float[channels * width * height];
        switch (channels) {
            case 3: {
                int[] channelIdx;
                if (inputColorFormat.equalsIgnoreCase("RGB")) {
                    channelIdx = new int[]{0, 1, 2};
                } else if (inputColorFormat.equalsIgnoreCase("BGR")) {
                    channelIdx = new int[]{2, 1, 0};
                } else {
                    Log.i(
                            TAG,
                            "Unknown color format " + inputColorFormat + ", only RGB and BGR color format is " +
                                    "supported!"
                    );
                    return Collections.emptyList();
                }
                int[] channelStride = new int[]{width * height, width * height * 2};
                int[] pixels = new int[width * height];
                scaleImage.getPixels(
                        pixels,
                        0,
                        scaleImage.getWidth(),
                        0,
                        0,
                        scaleImage.getWidth(),
                        scaleImage.getHeight()
                );
                for (int i = 0; i < pixels.length; i++) {
                    int color = pixels[i];
                    float[] rgb = new float[]{
                            Color.red(color) / 255.0f, Color.green(color) / 255.0f,
                            Color.blue(color) / 255.0f
                    };
                    inputData[i] = (rgb[channelIdx[0]] - inputMean[0]) / inputStd[0];
                    inputData[i + channelStride[0]] =
                            (rgb[channelIdx[1]] - inputMean[1]) / inputStd[1];
                    inputData[i + channelStride[1]] =
                            (rgb[channelIdx[2]] - inputMean[2]) / inputStd[2];
                }
                break;
            }
            case 1: {
                int[] pixels = new int[width * height];
                scaleImage.getPixels(
                        pixels,
                        0,
                        scaleImage.getWidth(),
                        0,
                        0,
                        scaleImage.getWidth(),
                        scaleImage.getHeight()
                );
                for (int i = 0; i < pixels.length; i++) {
                    int color = pixels[i];
                    float gray =
                            (Color.red(color) + Color.green(color) + Color.blue(color)) / 3.0f / 255.0f;
                    inputData[i] = (gray - inputMean[0]) / inputStd[0];
                }
                break;
            }
            default: {
                Log.i(
                        TAG,
                        "Unsupported channel size " + Integer.toString(channels) + ",  only channel 1 and 3 is " +
                                "supported!"
                );
                return Collections.emptyList();
            }
        }
        Log.i(
                TAG,
                "pixels " + inputData[0] + " " + inputData[1] + " " + inputData[2] + " " + inputData[3]
                        + " " + inputData[inputData.length / 2] + " " + inputData[inputData.length / 2 + 1] + " " + inputData[inputData.length - 2] + " " + inputData[inputData.length - 1]
        );
        Date end = new Date();
        preprocessTime = (end.getTime() - start.getTime());

        // Warm up
        for (int i = 0; i < warmupIterNum; i++) {
            paddlePredictor.runImage(inputData, width, height, channels, inputImage);
        }
        warmupIterNum = 0; // do not need warm
        // Run inference
        start = new Date();
        resultList = paddlePredictor.runImage(inputData, width, height, channels, inputImage);
        end = new Date();
        inferenceTime = (end.getTime() - start.getTime()) / inferIterNum;
        resultList = postProcess(resultList);
        return transformData(resultList);
    }

    @JavascriptInterface
    public List<OcrResult> ocr(Context appCtx, Bitmap inputImage, int cpuThreadNum, boolean useSlim) {
        while (paddlePredictor == null || !checkInitSuccess()) {
            initOcr(appCtx, cpuThreadNum, useSlim);
        }
        return runOcr(inputImage, cpuThreadNum);
    }

    @JavascriptInterface
    public String[] ocrText(Context appCtx, Bitmap bitmap, int cpuThreadNum, boolean useSlim) {
        List<OcrResult> wordsResult = ocr(appCtx, bitmap, cpuThreadNum, useSlim);
        String[] outputResult = new String[wordsResult.size()];
        for (int i = 0; i < wordsResult.size(); i++) {
            outputResult[i] = wordsResult.get(i).text;
            Log.i("outputResult", outputResult[i]); // show LOG in Logcat panel
        }
        return outputResult;
    }

    @JavascriptInterface
    public boolean releaseOcr() {
        releaseModel();
        initSuccess = false;
        return true;
    }

    public boolean isInitSuccess() {
        return initSuccess;
    }

    public void setInitSuccess(boolean initSuccess) {
        this.initSuccess = initSuccess;
    }

    public boolean getUseSlim() {
        return useSlim;
    }

    public void setUseSlim(boolean useSlim) {
        this.useSlim = useSlim;
    }

    public int getWarmupIterNum() {
        return warmupIterNum;
    }

    public void setWarmupIterNum(int warmupIterNum) {
        this.warmupIterNum = warmupIterNum;
    }

    public int getInferIterNum() {
        return inferIterNum;
    }

    public void setInferIterNum(int inferIterNum) {
        this.inferIterNum = inferIterNum;
    }

    public int getCpuThreadNum() {
        return cpuThreadNum;
    }

    public void setCpuThreadNum(int cpuThreadNum) {
        this.cpuThreadNum = cpuThreadNum;
    }

    public String getCpuPowerMode() {
        return cpuPowerMode;
    }

    public void setCpuPowerMode(String cpuPowerMode) {
        this.cpuPowerMode = cpuPowerMode;
    }

    public String getModelPath() {
        return modelPath;
    }

    public void setModelPath(String modelPath) {
        this.modelPath = modelPath;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public float getInferenceTime() {
        return inferenceTime;
    }

    public void setInferenceTime(float inferenceTime) {
        this.inferenceTime = inferenceTime;
    }

    public String getOutputResult() {
        return outputResult;
    }

    public void setOutputResult(String outputResult) {
        this.outputResult = outputResult;
    }

    public float getPreprocessTime() {
        return preprocessTime;
    }

    public void setPreprocessTime(float preprocessTime) {
        this.preprocessTime = preprocessTime;
    }

    public Bitmap getInputImage() {
        return inputImage;
    }

    /**
     * 原 Kotlin {@code var inputImage: Bitmap?} 的自定义 setter：赋值时复制一份 ARGB_8888 可变 Bitmap。
     */
    public void setInputImage(Bitmap value) {
        this.inputImage = value == null ? null : value.copy(Bitmap.Config.ARGB_8888, true);
    }

    public Bitmap getOutputImage() {
        return outputImage;
    }

    public void setOutputImage(Bitmap outputImage) {
        this.outputImage = outputImage;
    }
}
