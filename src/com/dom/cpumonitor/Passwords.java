package com.dom.cpumonitor;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.regex.*;
import javax.crypto.*;
import javax.crypto.spec.*;

/**
 * Passwords as cpu.xml holds them, in the form the SwingBench tools share: enc2(...) is written, the older enc(...) can
 * still be read, and env(NAME) stays a reference. The key is in the program, so this only keeps them from a casual look.
 */
final class Passwords {
    private static final char[] KEY="cA0TcCVrSvczVd3cXmlN".toCharArray();
    private static final byte[] OLD_SALT=HexFormat.of().parseHex("de331012de331012"),SALT=HexFormat.of().parseHex("a3f17c4e9b2d05886ae371b9d45f0c27");
    private static final int IV=16;
    private static final Pattern OLD=Pattern.compile("enc\\(([^)]+)\\)"),NEW=Pattern.compile("enc2\\(([^)]+)\\)");
    private Passwords() { }

    static boolean isScrambled(String password) { return NEW.matcher(password).matches(); }

    /** The form to save: a plain or older password scrambled, and anything already right left alone. */
    static String scramble(String password) throws GeneralSecurityException {
        if(password.isEmpty() || isScrambled(password) || PasswordReference.isReference(password)) return password;
        byte[] iv=new byte[IV]; new SecureRandom().nextBytes(iv);
        byte[] hidden=cipher(Cipher.ENCRYPT_MODE,iv).doFinal(reveal(password).getBytes(StandardCharsets.UTF_8)),all=Arrays.copyOf(iv,IV+hidden.length);
        System.arraycopy(hidden,0,all,IV,hidden.length);
        return "enc2("+Base64.getEncoder().encodeToString(all)+")";
    }
    /** The password itself. */
    static String reveal(String password) throws GeneralSecurityException {
        if(PasswordReference.isReference(password)) return PasswordReference.resolve(password,System::getenv);
        try {
            Matcher current=NEW.matcher(password),old=OLD.matcher(password);
            if(current.matches()) {
                byte[] all=Base64.getDecoder().decode(current.group(1));
                if(all.length<=IV) throw new GeneralSecurityException("Too short");
                return new String(cipher(Cipher.DECRYPT_MODE,Arrays.copyOf(all,IV)).doFinal(all,IV,all.length-IV),StandardCharsets.UTF_8);
            }
            if(old.matches()) {
                Cipher cipher=Cipher.getInstance("PBEWithMD5AndDES");
                cipher.init(Cipher.DECRYPT_MODE,SecretKeyFactory.getInstance("PBEWithMD5AndDES").generateSecret(new PBEKeySpec(KEY)),new PBEParameterSpec(OLD_SALT,20));
                return new String(cipher.doFinal(Base64.getMimeDecoder().decode(old.group(1))),StandardCharsets.UTF_8);
            }
        } catch(IllegalArgumentException | GeneralSecurityException e) {
            throw new GeneralSecurityException("The scrambled password can\u2019t be read",e);
        }
        return password;
    }
    private static Cipher cipher(int mode,byte[] iv) throws GeneralSecurityException {
        byte[] key=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(KEY,SALT,65536,256)).getEncoded();
        Cipher cipher=Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(mode,new SecretKeySpec(key,"AES"),new IvParameterSpec(iv)); return cipher;
    }
}
