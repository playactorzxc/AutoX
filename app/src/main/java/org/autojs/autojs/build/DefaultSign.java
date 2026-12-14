package org.autojs.autojs.build;

import android.util.Base64;

import com.stardust.pio.PFiles;

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;

import java.io.File;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.security.DigestOutputStream;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.SignatureException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Iterator;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Modified by wilinz on 2022/5/23
 * <p>
 * 由 Kotlin {@code object DefaultSign} 转换而来。
 * <p>
 * {@link #sign(File, OutputStream)} 在原 Kotlin 中不是 {@code @JvmStatic}，
 * 因此保持为实例方法，并保留 {@code public static final DefaultSign INSTANCE}。
 */
public final class DefaultSign {

    public static final DefaultSign INSTANCE = new DefaultSign();

    private DefaultSign() {
    }

    private static byte[] dBase64(String data) {
        return Base64.decode(data.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
    }

    private static void doDir(
            String prefix,
            File dir,
            ZipOutputStream zos,
            DigestOutputStream dos,
            Manifest m
    ) throws IOException {
        zos.putNextEntry(new ZipEntry(prefix));
        zos.closeEntry();
        File[] arr = dir.listFiles();
        int len = arr.length;
        for (int i = 0; i < len; i++) {
            File f = arr[i];
            if (f.isFile()) {
                doFile(prefix + f.getName(), f, zos, dos, m);
            } else {
                doDir(prefix + f.getName() + "/", f, zos, dos, m);
            }
        }
    }

    private static void doFile(
            String name,
            File f,
            ZipOutputStream zos,
            DigestOutputStream dos,
            Manifest m
    ) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        InputStream fis = FileUtils.openInputStream(f);
        IOUtils.copy(fis, dos);
        IOUtils.closeQuietly(fis);
        byte[] digests = dos.getMessageDigest().digest();
        zos.closeEntry();
        Attributes attr = new Attributes();
        attr.putValue("SHA1-Digest", eBase64(digests));
        m.getEntries().put(name, attr);
    }

    private static String eBase64(byte[] data) {
        return Base64.encodeToString(data, Base64.NO_WRAP);
    }

    private static Manifest generateSF(Manifest manifest) throws NoSuchAlgorithmException, IOException {
        MessageDigest md = MessageDigest.getInstance("SHA1");
        PrintStream print = new PrintStream(new DigestOutputStream(new OutputStream() {
            @Override
            public void write(byte[] arg0) {
            }

            @Override
            public void write(byte[] arg0, int arg1, int arg2) {
            }

            @Override
            public void write(int arg0) {
            }
        }, md), true, "UTF-8");
        Manifest sf = new Manifest();
        Map<String, Attributes> entries = manifest.getEntries();
        Iterator<Map.Entry<String, Attributes>> iterator = entries.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Attributes> entry = iterator.next();
            String key = entry.getKey();
            Attributes value = entry.getValue();
            print.print("Name: " + key + "\n");
            Iterator<Map.Entry<Object, Object>> iter = value.entrySet().iterator();
            while (iter.hasNext()) {
                Map.Entry<Object, Object> e = iter.next();
                Object key1 = e.getKey();
                Object value1 = e.getValue();
                print.print(key1 + ": " + value1 + "\n");
            }
            print.print("\r\n");
            print.flush();
            Attributes sfAttr = new Attributes();
            sfAttr.putValue("SHA1-Digest", eBase64(md.digest()));
            sf.getEntries().put(key, sfAttr);
        }
        return sf;
    }

    private static Signature instanceSignature() throws Exception {
        byte[] data =
                dBase64("MIIBVgIBADANBgkqhkiG9w0BAQEFAASCAUAwggE8AgEAAkEAoiZSqWnFDHA5sXKoDiUUO9JuL7cm/2dCck5MKumVvv+WfSg0jsovnywsFN0pifmdRSLmOdUkh0d0J+tOnSgtsQIDAQABAkEAihag5u3Qhds9BsViIUmqhZebhr8vUuqZR8cuTo1GnbSoOHIPbAgD3J8TDbC/CVqae8NrgwLp325Pem1Tuof/0QIhAN1hqft1K307bsljgw3iYKopGVZBHRXsjRnNL4edV9QrAiEAu4F+XtS1wohGLz5QtfuMFsQNo4l31mCjt6WpBDmSi5MCIQCB++YijxmJ3mueM5+vd0vqnVcTHghF5y6yB5fwuKHpIQIgInnS1Hjj2prX3MPmby+LOHxfzZvvDtnCAHhTNVWonkUCIQCvV8l+SpL6Vh1nQ/2EKFJo2dbZB3wKG/BEYsFkPFbn9w==");
        KeyFactory rSAKeyFactory = KeyFactory.getInstance("RSA");
        PrivateKey privateKey = rSAKeyFactory.generatePrivate(new PKCS8EncodedKeySpec(data));
        Signature signature = Signature.getInstance("SHA1withRSA");
        signature.initSign(privateKey);
        return signature;
    }

    public void sign(File dir, OutputStream out) throws Exception {
        File[] files = new File(dir, "META-INF").listFiles();
        if (files != null) {
            for (File it : files) {
                if (fileExtension(it).matches("MF|SF|RSA")) {
                    it.delete();
                }
            }
        }
        ZipOutputStream zos = new ZipOutputStream(out);
        Manifest manifest = new Manifest();
        String sha1Manifest = writeMF(dir, manifest, zos);
        Manifest sf = generateSF(manifest);
        byte[] sign = writeSF(zos, sf, sha1Manifest);
        writeRSA(zos, sign);
        IOUtils.closeQuietly(zos);
    }

    private static String writeMF(File dir, Manifest manifest, ZipOutputStream zos)
            throws NoSuchAlgorithmException, IOException {
        MessageDigest md = MessageDigest.getInstance("SHA1");
        DigestOutputStream dos = new DigestOutputStream(zos, md);
        zipAndSha1(dir, zos, dos, manifest);
        Attributes main = manifest.getMainAttributes();
        main.putValue("Manifest-Version", "1.0");
        main.putValue("Created-By", "Auto.js");
        zos.putNextEntry(new ZipEntry("META-INF/MANIFEST.MF"));
        manifest.write(dos);
        zos.closeEntry();
        return eBase64(md.digest());
    }

    private static void writeRSA(ZipOutputStream zos, byte[] sign) throws IOException {
        zos.putNextEntry(new ZipEntry("META-INF/CERT.RSA"));
        zos.write(dBase64("MIIB5gYJKoZIhvcNAQcCoIIB1zCCAdMCAQExCzAJBgUrDgMCGgUAMAsGCSqGSIb3DQEHAaCCATYwggEyMIHdoAMCAQICBCunMokwDQYJKoZIhvcNAQELBQAwDzENMAsGA1UEAxMEVGVzdDAeFw0xMjA0MjIwODQ1NDdaFw0xMzA0MjIwODQ1NDdaMA8xDTALBgNVBAMTBFRlc3QwXDANBgkqhkiG9w0BAQEFAANLADBIAkEAoiZSqWnFDHA5sXKoDiUUO9JuL7cm/2dCck5MKumVvv+WfSg0jsovnywsFN0pifmdRSLmOdUkh0d0J+tOnSgtsQIDAQABoyEwHzAdBgNVHQ4EFgQUVL2yOinUwpARE1tOPxc1bf4WrTgwDQYJKoZIhvcNAQELBQADQQAnj/eZwhqwb2tgSYNvgRo5bBNNCpJbQ4alEeP/MLSIWf2nZpAix8T3oS9X2affQtAgctPATcKQaiH2B4L7FKlVMXoweAIBATAXMA8xDTALBgNVBAMTBFRlc3QCBCunMokwCQYFKw4DAhoFADANBgkqhkiG9w0BAQEFAARA"));
        zos.write(sign);
        zos.closeEntry();
    }

    private static byte[] writeSF(ZipOutputStream zos, Manifest sf, String sha1Manifest) throws Exception {
        Signature signature = instanceSignature();
        zos.putNextEntry(new ZipEntry("META-INF/CERT.SF"));
        SignatureOutputStream out = new SignatureOutputStream(zos, signature);
        out.write("Signature-Version: 1.0\r\n".getBytes(StandardCharsets.UTF_8));
        // 原 Kotlin 为 raw string，其中的 "\n" 是字面量的反斜杠 + n，此处保持不变。
        out.write(
                ("Created-By: tiny-sign-" + DefaultSign.class.getPackage().getImplementationVersion() + "\\n")
                        .getBytes(StandardCharsets.UTF_8)
        );
        out.write("SHA1-Digest-Manifest: ".getBytes(StandardCharsets.UTF_8));
        out.write(sha1Manifest.getBytes(StandardCharsets.UTF_8));
        out.write(13);
        out.write(10);
        sf.write(out);
        zos.closeEntry();
        return signature.sign();
    }

    private static void zipAndSha1(File dir, ZipOutputStream zos, DigestOutputStream dos, Manifest m)
            throws NoSuchAlgorithmException, IOException {
        File metaDir = new File(dir, "META-INF");
        if (!metaDir.exists()) {
            metaDir.mkdirs();
        }
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        for (File element : children) {
            if (!PFiles.getExtension(element.getName()).matches("MF|RSA|SF")) {
                if (element.isFile()) {
                    doFile(element.getName(), element, zos, dos, m);
                } else {
                    doDir(element.getName() + "/", element, zos, dos, m);
                }
            }
        }
    }

    /**
     * 等价于 Kotlin 的 {@code File.extension}（即 {@code name.substringAfterLast('.', "")}）。
     */
    private static String fileExtension(File file) {
        String name = file.getName();
        int i = name.lastIndexOf('.');
        return i < 0 ? "" : name.substring(i + 1);
    }

    private static class SignatureOutputStream extends FilterOutputStream {

        private final Signature mSignature;

        SignatureOutputStream(OutputStream out, Signature mSignature) {
            super(out);
            this.mSignature = mSignature;
        }

        @Override
        public void write(byte[] buffer) throws IOException {
            try {
                mSignature.update(buffer);
            } catch (SignatureException var3) {
                throw new IOException("SignatureException: " + var3);
            }
            out.write(buffer);
        }

        @Override
        public void write(byte[] b, int off, int len) throws IOException {
            try {
                mSignature.update(b, off, len);
            } catch (SignatureException var5) {
                throw new IOException("SignatureException: " + var5);
            }
            out.write(b, off, len);
        }

        @Override
        public void write(int b) throws IOException {
            try {
                mSignature.update((byte) b);
            } catch (SignatureException var3) {
                throw new IOException("SignatureException: " + var3);
            }
            out.write(b);
        }
    }
}
