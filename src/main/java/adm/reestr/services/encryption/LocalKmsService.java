package adm.reestr.services.encryption;

import adm.reestr.Util.AESGCMUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Service
@Profile("dev")
public class LocalKmsService implements KeyManagementService {

    private final SecretKey kek;

    public LocalKmsService(@Value("${local.kms.secretKey}") String base64Key) {
        System.out.println("Loaded secretKey: " + base64Key);
        byte[] keyBytes = Base64.getDecoder().decode(base64Key);
        this.kek = new SecretKeySpec(keyBytes, "AES");
    }

    @Override
    public byte[] encryptKey(byte[] dek) throws Exception {
        // простое AES-GCM/NoPadding на лету, как в FileCryptoService
        return AESGCMUtil.aesGcmEncrypt(dek, kek);
    }

    @Override
    public byte[] decryptKey(byte[] encryptedDek) throws Exception {
        return AESGCMUtil.aesGcmDecrypt(encryptedDek, kek);
    }


}
