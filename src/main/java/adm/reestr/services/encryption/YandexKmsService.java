package adm.reestr.services.encryption;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("prod")
public class YandexKmsService implements KeyManagementService{


    @Override
    public byte[] encryptKey(byte[] dek) {
        return new byte[0];
    }

    @Override
    public byte[] decryptKey(byte[] encryptedDek) {
        return new byte[0];
    }
}
