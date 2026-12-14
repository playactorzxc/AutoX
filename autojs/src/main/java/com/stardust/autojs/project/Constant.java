package com.stardust.autojs.project;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * @author wilinz
 * @date 2022/5/23
 */
public final class Constant {

    public static final Constant INSTANCE = new Constant();

    private Constant() {
    }

    public static final class Libraries {

        public static final Libraries INSTANCE = new Libraries();

        private static final List<String> OPEN_CV = Collections.unmodifiableList(Arrays.asList(
                "libopencv_java4.so",
                "libc++_shared.so"
        ));

        private static final List<String> GOOGLE_ML_KIT_OCR =
                Collections.unmodifiableList(Arrays.asList("libmlkit_google_ocr_pipeline.so"));

        private static final List<String> PADDLE_OCR = Collections.unmodifiableList(Arrays.asList(
                "libc++_shared.so",
                "libpaddle_light_api_shared.so",
                "libhiai.so",
                "libhiai_ir.so",
                "libhiai_ir_build.so",
                "libNative.so"
        ));

        private static final List<String> TESSERACT_OCR = Collections.unmodifiableList(Arrays.asList(
                "libtesseract.so",
                "libpng.so",
                "libleptonica.so",
                "libjpeg.so"
        ));

        private static final List<String> P7ZIP =
                Collections.unmodifiableList(Arrays.asList("libp7zip.so"));

        private static final List<String> TERMINAL_EMULATOR = Collections.unmodifiableList(Arrays.asList(
                "libjackpal-androidterm5.so",
                "libjackpal-termexec2.so"
        ));

        private Libraries() {
        }

        public static List<String> getOPEN_CV() {
            return OPEN_CV;
        }

        public static List<String> getGOOGLE_ML_KIT_OCR() {
            return GOOGLE_ML_KIT_OCR;
        }

        public static List<String> getPADDLE_OCR() {
            return PADDLE_OCR;
        }

        public static List<String> getTESSERACT_OCR() {
            return TESSERACT_OCR;
        }

        public static List<String> getP7ZIP() {
            return P7ZIP;
        }

        public static List<String> getTERMINAL_EMULATOR() {
            return TERMINAL_EMULATOR;
        }
    }

    public static final class Assets {

        public static final Assets INSTANCE = new Assets();

        public static final String PADDLE_OCR = "/models";
        public static final String PROJECT = "/project";
        public static final String GOOGLE_ML_KIT_OCR = "/mlkit-google-ocr-models";

        private Assets() {
        }
    }

    public static final class Permissions {

        public static final Permissions INSTANCE = new Permissions();

        public static final String ACCESSIBILITY_SERVICES = "accessibility_services";
        public static final String BACKGROUND_START = "background_start";
        public static final String DRAW_OVERLAY = "draw_overlay";

        private Permissions() {
        }
    }

    public static final class Protocol {

        public static final Protocol INSTANCE = new Protocol();

        public static final String ASSETS = "file:///android_asset";

        private Protocol() {
        }
    }

    public static final class Abi {

        public static final Abi INSTANCE = new Abi();

        public static final String ARM64_V8A = "arm64-v8a";
        public static final String ARMEABI_V7A = "armeabi-v7a";
        public static final String X86 = "x86";
        public static final String X86_64 = "x86_64";

        private static final List<String> ABIS =
                Collections.unmodifiableList(Arrays.asList(ARM64_V8A, ARMEABI_V7A, X86, X86_64));

        private Abi() {
        }

        public static List<String> getAbis() {
            return ABIS;
        }
    }

    public static final class ResourceId {

        public static final ResourceId INSTANCE = new ResourceId();

        public static final String LAUNCHER_ICON = "ic_launcher";
        public static final String SPLASH_ICON = "autojs_logo";

        private ResourceId() {
        }
    }
}
