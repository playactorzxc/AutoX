package com.stardust.autojs.runtime.api;

import android.util.Log;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions;
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions;
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions;
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.stardust.autojs.core.image.ImageWrapper;
import com.stardust.autojs.core.mlkit.GoogleMLKitOcrResult;

import java.util.List;
import java.util.concurrent.CountDownLatch;

import kotlin.jvm.functions.Function1;

/**
 * Created by Stardust on 2017/5/20.
 */
public class GoogleMLKit {

    public static final String TAG = "mlkit";

    private static com.google.mlkit.vision.text.TextRecognizerOptionsInterface getLanguage(String language) {
        if ("zh".equals(language)) {
            return new ChineseTextRecognizerOptions.Builder().build();
        }
        if ("sa".equals(language)) {
            return new DevanagariTextRecognizerOptions.Builder().build();
        }
        if ("ja".equals(language)) {
            return new JapaneseTextRecognizerOptions.Builder().build();
        }
        if ("ko".equals(language)) {
            return new KoreanTextRecognizerOptions.Builder().build();
        }
        return new TextRecognizerOptions.Builder().build();
    }

    private static GoogleMLKitOcrResult mapToOcrResults(Text result) {
        GoogleMLKitOcrResult ocrResult = new GoogleMLKitOcrResult(
                0,
                -1f,
                result.getText(),
                null,
                null,
                null
        );
        List<Text.TextBlock> blocks = result.getTextBlocks();
        java.util.List<GoogleMLKitOcrResult> children = new java.util.ArrayList<>();
        for (Text.TextBlock block : blocks) {
            java.util.List<GoogleMLKitOcrResult> lines = new java.util.ArrayList<>();
            for (Text.Line line : block.getLines()) {
                java.util.List<GoogleMLKitOcrResult> elements = new java.util.ArrayList<>();
                for (Text.Element e : line.getElements()) {
                    elements.add(new GoogleMLKitOcrResult(
                            3,
                            e.getConfidence(),
                            e.getText(),
                            e.getRecognizedLanguage(),
                            e.getBoundingBox(),
                            null
                    ));
                }
                lines.add(new GoogleMLKitOcrResult(
                        2,
                        line.getConfidence(),
                        line.getText(),
                        line.getRecognizedLanguage(),
                        line.getBoundingBox(),
                        elements
                ));
            }
            children.add(new GoogleMLKitOcrResult(
                    1,
                    -1f,
                    block.getText(),
                    block.getRecognizedLanguage(),
                    block.getBoundingBox(),
                    lines
            ));
        }
        ocrResult.setChildren(children);
        return ocrResult;
    }

    public GoogleMLKitOcrResult ocr(ImageWrapper imageWrapper, String language) {
        TextRecognizer textRecognizer = TextRecognition.getClient(getLanguage(language));
        final GoogleMLKitOcrResult[] ocrResults = new GoogleMLKitOcrResult[1];
        CountDownLatch controller = new CountDownLatch(1);

        textRecognizer.process(InputImage.fromBitmap(imageWrapper.getBitmap(), 0))
                .addOnSuccessListener(result -> {
                    Log.d(TAG, "ocr: success");
                    ocrResults[0] = mapToOcrResults(result);
                })
                .addOnFailureListener(e -> {
                    e.printStackTrace();
                })
                .addOnCompleteListener(task -> controller.countDown());

        try {
            controller.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
        return ocrResults[0];
    }

    public String ocrText(ImageWrapper imageWrapper, String language) {
        TextRecognizer textRecognizer = TextRecognition.getClient(getLanguage(language));
        final String[] ocrResults = new String[]{""};
        CountDownLatch controller = new CountDownLatch(1);

        textRecognizer.process(InputImage.fromBitmap(imageWrapper.getBitmap(), 0))
                .addOnSuccessListener(result -> {
                    Log.d(TAG, "ocrText: success");
                    ocrResults[0] = result.getText();
                })
                .addOnFailureListener(e -> {
                    e.printStackTrace();
                })
                .addOnCompleteListener(task -> controller.countDown());

        try {
            controller.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
        return ocrResults[0];
    }

    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static String getTAG() {
            return TAG;
        }

        public static com.google.mlkit.vision.text.TextRecognizerOptionsInterface getLanguage(
                String language) {
            return GoogleMLKit.getLanguage(language);
        }
    }
}
