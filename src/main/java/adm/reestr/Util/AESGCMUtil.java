package adm.reestr.Util;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.security.SecureRandom;
import java.util.Arrays;

public class AESGCMUtil {

    private static final String ENCRYPTION_ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_SIZE = 12; // 96 бит
    private static final int TAG_SIZE = 128; // 128 бит


    public static byte[] aesGcmEncrypt(byte[] plaintext, SecretKey key) throws Exception{
        /* Генерация IV */
        byte[] iv = new byte[IV_SIZE];
        SecureRandom random = new SecureRandom();
        random.nextBytes(iv);

        /*Инициализация шифра*/
        Cipher cipher = Cipher.getInstance(ENCRYPTION_ALGORITHM);
        GCMParameterSpec spec = new GCMParameterSpec(TAG_SIZE, iv);
        cipher.init(Cipher.ENCRYPT_MODE, key, spec);

        /*Шифрование данных*/
        byte[] ciphertext = cipher.doFinal(plaintext);

        /*Объединение IV и зашифрованных данных*/
        byte[] encrypted = new byte[IV_SIZE + ciphertext.length];
        System.arraycopy(iv, 0, encrypted, 0, IV_SIZE);
        System.arraycopy(ciphertext, 0, encrypted, IV_SIZE, ciphertext.length);

        return encrypted;
    }
    public static byte[] aesGcmDecrypt(byte[] encryptedData, SecretKey key) throws Exception{
        /*Извлечение IV и зашифрованных данных*/
        byte[] iv = Arrays.copyOfRange(encryptedData, 0, IV_SIZE);
        byte[] ciphertext = Arrays.copyOfRange(encryptedData, IV_SIZE, encryptedData.length);

        /*Инициализация шифра для расшифровки*/
        Cipher cipher = Cipher.getInstance(ENCRYPTION_ALGORITHM);
        GCMParameterSpec spec = new GCMParameterSpec(TAG_SIZE, iv);
        cipher.init(Cipher.DECRYPT_MODE, key, spec);

        /*Расшифровка данных*/
        return cipher.doFinal(ciphertext);
    }
}
