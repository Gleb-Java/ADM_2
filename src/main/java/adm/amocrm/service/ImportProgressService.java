package adm.amocrm.service;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ImportProgressService {

    // Храним активные подписки: sseId -> emitter
    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    // Клиент подписывается на поток
    public SseEmitter subscribe(String sseId) {
        // 0L = без таймаута (или поставьте, например, 30_000L)
        SseEmitter emitter = new SseEmitter(0L);
        emitters.put(sseId, emitter);

        // При завершении/таймауте/ошибке — очищаем
        emitter.onCompletion(() -> emitters.remove(sseId));
        emitter.onTimeout(() -> emitters.remove(sseId));
        emitter.onError(e -> emitters.remove(sseId));

        // Можно отправить приветственное сообщение (не обязательно)
        try {
            emitter.send(SseEmitter.event().name("log").data("🔌 Подключение к потоку логов установлено"));
        } catch (IOException ignored) {}

        return emitter;
    }

    // Отправка строки прогресса (без падения, если подписки нет)
    public void progress(String sseId, String message) {
        SseEmitter emitter = emitters.get(sseId);
        if (emitter == null) return; // никто не слушает — просто пропускаем

        try {
            emitter.send(SseEmitter.event().name("log").data(message));
        } catch (IOException e) {
            emitters.remove(sseId);
        }
    }

    // Завершить поток (чтобы на фронте закрылся EventSource)
    public void complete(String sseId) {
        SseEmitter emitter = emitters.remove(sseId);
        if (emitter != null) {
            try { emitter.send(SseEmitter.event().name("log").data("✅ Поток логов завершён")); }
            catch (IOException ignored) {}
            emitter.complete();
        }
    }
}