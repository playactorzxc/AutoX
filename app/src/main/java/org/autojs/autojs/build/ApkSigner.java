package org.autojs.autojs.build;

import com.stardust.pio.PFile;

import org.autojs.autojs.Pref;
import org.autojs.autojs.build.apksigner.CertCreator;
import org.autojs.autojs.build.apksigner.CertCreator.DistinguishedNameValues;
import org.autojs.autojs.build.apksigner.KeyStoreFileManager;
import org.autojs.autojs.build.apksigner.ZipSigner;

import java.io.File;
import java.io.FileNotFoundException;
import java.security.PrivateKey;
import java.security.UnrecoverableKeyException;
import java.security.cert.X509Certificate;
import java.util.ArrayList;

/**
 * Created by Cc on 2021/04/15
 * Modified by wilinz on 2022/5/23
 * <p>
 * 由 Kotlin {@code object ApkSigner} 转换而来。
 * <p>
 * {@code @JvmStatic} 成员保持为静态方法；未标注 {@code @JvmStatic} 的
 * {@link #sign(String, String, File, File)} 与 {@link #deleteKeyStore(String)} 保持为实例方法，
 * 并保留 {@code public static final ApkSigner INSTANCE}。
 */
public final class ApkSigner {

    public static final ApkSigner INSTANCE = new ApkSigner();

    private ApkSigner() {
    }

    public void sign(String keystorePath, String keyPassword, File oldApk, File newApk) throws Exception {
        File keystoreFile = new File(keystorePath);
        if (!keystoreFile.exists()) {
            throw new FileNotFoundException("keystore不存在");
        }
        try {
            char[] password = keyPassword.toCharArray();
            java.security.KeyStore keyStore = KeyStoreFileManager.loadKeyStore(keystorePath, null);
            String alias = keyStore.aliases().nextElement();
            X509Certificate publicKey = (X509Certificate) keyStore.getCertificate(alias);
            PrivateKey privateKey = (PrivateKey) keyStore.getKey(alias, password);
            ZipSigner.signZip(publicKey, privateKey, "SHA1withRSA", oldApk.getPath(), newApk.getPath());
        } catch (UnrecoverableKeyException e) {
            throw new UnrecoverableKeyException("密码错误");
        }
    }

    public void deleteKeyStore(String path) {
        new File(path).delete();
    }

    public static boolean createKeyStore(
            String keystorePath, String alias,
            String password, int year, String country,
            String name, String org, String unit, String province, String city
    ) {
        try {
            char[] keyPassword = password.toCharArray();
            DistinguishedNameValues nameValues = new DistinguishedNameValues();
            nameValues.setCountry(country);
            nameValues.setCommonName(name);
            nameValues.setOrganization(org);
            nameValues.setOrganizationalUnit(unit);
            nameValues.setState(province);
            nameValues.setLocality(city);
            CertCreator.createKeystoreAndKey(
                    keystorePath, keyPassword, "RSA", 2048, alias, keyPassword, "SHA1withRSA",
                    year, nameValues
            );
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
        return true;
    }

    public static ArrayList<ApkKeyStore> loadKeyStore() {
        ArrayList<ApkKeyStore> list = new ArrayList<>();
        try {
            PFile dir = new PFile(Pref.getKeyStorePath());
            if (!dir.exists()) {
                dir.mkdirs();
            }
            PFile[] files = dir.listFiles();
            if (files != null) {
                for (PFile file : files) {
                    if (file.isFile()) {
                        java.security.KeyStore keyStore = KeyStoreFileManager.loadKeyStore(file.getPath(), null);
                        String alias = keyStore.aliases().nextElement();
                        ApkKeyStore item = new ApkKeyStore();
                        item.setPath(file.getPath());
                        item.setName(file.getSimplifiedPath());
                        item.setAlias(alias);
                        String password = Pref.getKeyStorePassWord(file.getName());
                        item.setPassword(password);
                        item.setVerified(!password.isEmpty());
                        list.add(item);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public static ApkKeyStore loadApkKeyStore(String path) {
        try {
            PFile file = new PFile(path);
            if (!file.exists()) {
                return null;
            }
            java.security.KeyStore keyStore = KeyStoreFileManager.loadKeyStore(file.getPath(), null);
            String alias = keyStore.aliases().nextElement();
            ApkKeyStore item = new ApkKeyStore();
            item.setPath(file.getPath());
            item.setName(file.getSimplifiedPath());
            item.setAlias(alias);
            String password = Pref.getKeyStorePassWord(file.getName());
            item.setPassword(password);
            item.setVerified(!password.isEmpty());
            return item;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public static boolean checkKeyStore(String keystorePath, String keyPassword) {
        try {
            File keystoreFile = new File(keystorePath);
            if (!keystoreFile.exists()) {
                return false;
            }
            char[] password = keyPassword.toCharArray();
            java.security.KeyStore keyStore = KeyStoreFileManager.loadKeyStore(keystorePath, null);
            String alias = keyStore.aliases().nextElement();
            X509Certificate publicKey = (X509Certificate) keyStore.getCertificate(alias);
            PrivateKey privateKey = (PrivateKey) keyStore.getKey(alias, password);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
