package zhao.arsceditor;

import zhao.arsceditor.ResDecoder.ARSCCallBack;
import zhao.arsceditor.ResDecoder.data.ResTable;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import kotlin.Unit;
import kotlin.jvm.functions.Function5;

public class ArscUtil {

    public static final class Companion {
        private Companion() {
        }

        // 存储资源Configs的集合
        public static List<String> Configs = null;

        // 存储资源种类的集合
        public static List<String> Types = null;

        // 资源类型常量
        public static final String TAG = "ArscUtil";
        public static final int ARSC = 0;
        public static final int AXML = 1;
        public static final int DEX = 2;
    }

    // 资源类型常量（const val 编译到外层类上）
    public static final String TAG = "ArscUtil";
    public static final int ARSC = 0;
    public static final int AXML = 1;
    public static final int DEX = 2;

    // 外层类的 static 转发方法，便于 ArscUtil.getConfigs() 形式的调用
    public static List<String> getConfigs() {
        return Companion.Configs;
    }

    public static void setConfigs(List<String> configs) {
        Companion.Configs = configs;
    }

    public static List<String> getTypes() {
        return Companion.Types;
    }

    public static void setTypes(List<String> types) {
        Companion.Types = types;
    }

    // 存储字符串的集合
    private List<String> txtOriginal = new ArrayList<>();

    // 存储修改后的字符串的集合
    private List<String> txtTranslated = new ArrayList<>();

    // 存储字符串在资源中对应的键
    private List<String> txtTranslatedKey = new ArrayList<>();

    // 存储资源的集合
    private final List<Map<String, String>> resources = new ArrayList<>();

    // ARSC解析器
    private final AndrolibResources mAndRes = new AndrolibResources();

    // 字符串是否修改
    private boolean isChanged = false;

    // 资源类型
    private final int ResType = 0;

    public List<String> getTxtOriginal() {
        return txtOriginal;
    }

    public void setTxtOriginal(List<String> txtOriginal) {
        this.txtOriginal = txtOriginal;
    }

    public List<String> getTxtTranslated() {
        return txtTranslated;
    }

    public void setTxtTranslated(List<String> txtTranslated) {
        this.txtTranslated = txtTranslated;
    }

    public List<String> getTxtTranslatedKey() {
        return txtTranslatedKey;
    }

    public void setTxtTranslatedKey(List<String> txtTranslatedKey) {
        this.txtTranslatedKey = txtTranslatedKey;
    }

    public boolean isChanged() {
        return isChanged;
    }

    public void setChanged(boolean changed) {
        this.isChanged = changed;
    }

    private void open(
            String resFile,
            Function5<? super String, ? super String, ? super String, ? super String, ? super Integer, Unit> callback
    ) throws IOException {
        try (InputStream input = new FileInputStream(resFile)) {
            if (resFile.endsWith(".arsc")) {
                open(input, ARSC, callback);
            } else if (resFile.endsWith(".xml")) {
                open(input, AXML);
            } else if (resFile.endsWith(".dex")) {
                open(input, DEX);
            } else {
                throw new IOException("Unsupported FileType");
            }
        }
    }

    private void open(
            InputStream resInputStream,
            int resType
    ) {
        open(resInputStream, resType, null);
    }

    private void open(
            InputStream resInputStream,
            int resType,
            Function5<? super String, ? super String, ? super String, ? super String, ? super Integer, Unit> callback
    ) {
        // 如果储存资源类型的列表未初始化
        if (Companion.Types == null) {
            // 初始化储存资源类型的列表
            Companion.Types = new ArrayList<>();
        }

        // 实现资源回调接口
        final ARSCCallBack arscCallBack = new ARSCCallBack() {
            @Override
            public void back(String config, String type, String key, String value, int id) {
                if (key == null || type == null) {
                    return;
                }
                if (callback != null) {
                    callback.invoke(config, type, key, value, id);
                }
                // 这里是为了出去一些不能编辑的字符串
                // 初始化键值映射
                Map<String, String> values = new HashMap<>();
                // 向映射中添加资源的键
                values.put(MyObj.NAME, key);
                // 向映射中添加资源的值
                values.put(MyObj.VALUE, value);
                // 向映射中添加资源的种类
                values.put(MyObj.TYPE, type);
                // 向映射中添加资源的Config
                values.put(MyObj.CONFIG, config);
                // 向资源中添加该映射
                resources.add(values);
                List<String> types = Companion.Types;
                // 如果资源种类集合中不存在该种类
                if (types == null || !types.contains(type)) {
                    // 向其中添加该种类
                    if (types != null) {
                        types.add(type);
                    }
                }
            }
        };
        try {
            mAndRes.decodeARSC(getResTable(resInputStream), arscCallBack);
        } catch (IOException e) {
            e.printStackTrace();
        }
        List<String> types = Companion.Types;
        if (types != null) {
            types.sort(null);
        }
    }

    // 获取ARSC文件的ResTable的方法
    public ResTable getResTable(InputStream ARSCStream) throws IOException {
        return mAndRes.getResTable(ARSCStream);
    }

    // 一个储存键的类
    public static final class MyObj {
        public static final MyObj INSTANCE = new MyObj();

        private MyObj() {
        }

        public static final String NAME = "name";
        public static final String VALUE = "value";
        public static final String TYPE = "type";
        public static final String CONFIG = "config";
    }

    public void openArsc(
            String filename,
            Function5<? super String, ? super String, ? super String, ? super String, ? super Integer, Unit> callback
    ) {
        try {
            open(filename, callback);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void openArsc(String filename) {
        openArsc(filename, null);
    }

    public void saveArsc(String oldFileName, String newFileName) {
        File oldFile = new File(oldFileName);
        File newFile = new File(newFileName);
        try (InputStream input = new FileInputStream(oldFile)) {
            try (OutputStream out = new FileOutputStream(newFile)) {
                mAndRes.mARSCDecoder.write(out, input, txtOriginal, txtTranslated);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        isChanged = false;
    }

    public void getResouces(String key, String cfg) {
        // 如果储存Config的列表未初始化
        List<String> configs = Companion.Configs;
        if (configs == null) {
            // 初始化Config列表
            configs = new ArrayList<>();
            Companion.Configs = configs;
        }

        // 检查是否发生改变
        for (String str : txtTranslated) {
            if (!"".equals(str)) {
                isChanged = true;
            }
            break;
        }
        if (isChanged) {
            // 排序整理修改后的内容，以方便一一写入
            for (int i = 0; i < txtOriginal.size(); i++) {
                mAndRes.mARSCDecoder.mTableStrings.sortStringBlock(
                        txtOriginal.get(i), txtTranslated.get(i)
                );
            }
        }

        // 清除几个列表中的元素
        txtOriginal.clear();
        txtTranslated.clear();
        txtTranslatedKey.clear();
        configs.clear();
        for (Map<String, String> resource : resources) {
            // 获取资源的键
            String name = resource.get(MyObj.NAME);
            // 获取资源的值
            String value = resource.get(MyObj.VALUE);
            // 获取资源类型
            String type = resource.get(MyObj.TYPE);
            // 获取资源分支
            String config = resource.get(MyObj.CONFIG);
            //            System.out.println("NAME: " + NAME + " VALUE: " + VALUE + " TYPE: " + TYPE + " CONGIG: " + CONFIG);
            // 如果资源的Config开头存在-符号，并且Config列表中不存在该资源的Config元素，并且资源种类是params[0]的值
            if (config.startsWith("-") && !configs.contains(config.substring(1)) && key.equals(type)) // 向Config列表中添加元素
                configs.add(config.substring(1));
            else if (!config.startsWith("-") && !configs.contains(config) && key.equals(type))
                configs.add(config);

            // 如果Config列表中存在该资源的Config元素
            if (key.equals(type)) {
                // 如果Config是params[1]的值或者是
                if (config.equals(cfg) || config.equals("-" + cfg)) {
                    // 向储存字符串的列表中添加字符串成员
                    txtOriginal.add(value);
                    // 向储存修改后的字符串的列表中添加空成员
                    txtTranslated.add("");
                    // 向储存资源的键的列表添加键
                    txtTranslatedKey.add(name);
                }
            }
        }
        configs.sort(null);
    }

    public void changeResource(String key, String value) {
        int position = txtTranslatedKey.indexOf(key);
        if (position == -1) {
            return;
        }
        System.out.println("txtTranslated: " + txtOriginal.get(position));
        txtTranslated.remove(position);
        // 向当前位置添加新的内容，以此实现文本的更新
        txtTranslated.add(position, value);
    }

}
