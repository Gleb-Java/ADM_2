package adm.amocrm.store;

import adm.amocrm.dto.TokenResponse;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class TokenStore {
    private final ConcurrentHashMap<String, TokenResponse> store = new ConcurrentHashMap<>();

    public void save(String key, TokenResponse tokens) {
        store.put(key, tokens);
    }

    public TokenResponse get(String key) {
        return store.get(key);
    }
}
