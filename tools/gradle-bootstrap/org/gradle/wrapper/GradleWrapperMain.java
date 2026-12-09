package org.gradle.wrapper;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;

/** Offline-packaged bootstrap: downloads the official Gradle 8.9 wrapper on first use. */
public final class GradleWrapperMain {
    private static final String SHA = "498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17";
    private static String digest(Path p) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = Files.newInputStream(p)) { byte[] b = new byte[8192]; int n; while ((n = in.read(b)) != -1) md.update(b,0,n); }
        StringBuilder s = new StringBuilder(); for (byte b : md.digest()) s.append(String.format("%02x", b & 255)); return s.toString();
    }
    public static void main(String[] args) throws Exception {
        Path self = Paths.get(GradleWrapperMain.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path dir = self.getParent();
        Path official = dir.resolve("gradle-wrapper-runtime.jar");
        if (!Files.isRegularFile(official) || !SHA.equals(digest(official))) {
            Path tmp = Files.createTempFile(dir,"wrapper-",".tmp");
            try {
                URL url = new URL("https://raw.githubusercontent.com/gradle/gradle/v8.9.0/gradle/wrapper/gradle-wrapper.jar");
                URLConnection connection = url.openConnection(); connection.setConnectTimeout(20000); connection.setReadTimeout(30000);
                try (InputStream in = connection.getInputStream()) { Files.copy(in,tmp,StandardCopyOption.REPLACE_EXISTING); }
                if (!SHA.equals(digest(tmp))) throw new IOException("Official wrapper SHA-256 mismatch");
                Files.move(tmp,official,StandardCopyOption.REPLACE_EXISTING);
            } finally { Files.deleteIfExists(tmp); }
        }
        Files.copy(dir.resolve("gradle-wrapper.properties"),dir.resolve("gradle-wrapper-runtime.properties"),StandardCopyOption.REPLACE_EXISTING);
        String java = Paths.get(System.getProperty("java.home"),"bin",System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();
        List<String> command = new ArrayList<>(Arrays.asList(java,"-classpath",official.toString(),"org.gradle.wrapper.GradleWrapperMain"));
        command.addAll(Arrays.asList(args));
        System.exit(new ProcessBuilder(command).inheritIO().start().waitFor());
    }
}
