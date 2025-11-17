package adm.reestr.services.encryption;

public interface KeyManagementService {
    /**
     * Шифрует переданный DEK (Data Encryption Key) с помощью KEK.
     * Возвращает зашифрованный DEK.
     */
    byte[] encryptKey(byte[] dek) throws Exception;

    /**
     * Дешифрует зашифрованный DEK и возвращает оригинальный DEK.
     */
    byte[] decryptKey(byte[] encryptedDek) throws Exception;
}
