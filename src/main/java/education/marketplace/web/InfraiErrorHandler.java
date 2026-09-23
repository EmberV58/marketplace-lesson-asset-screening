package education.marketplace.web;

import com.openai.errors.OpenAIServiceException;
import education.marketplace.client.InfraiException;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public final class InfraiErrorHandler {
    @ExceptionHandler(InfraiException.class)
    ResponseEntity<Map<String, Object>> handle(InfraiException error) {
        int status = error.status() >= 400 && error.status() < 500 ? error.status() : 502;
        return ResponseEntity.status(status).body(Map.of(
                "error", error.code(),
                "message", error.getMessage()));
    }

    @ExceptionHandler(OpenAIServiceException.class)
    ResponseEntity<Map<String, Object>> handle(OpenAIServiceException error) {
        int status = error.statusCode() >= 400 && error.statusCode() < 500
                ? error.statusCode()
                : 502;
        return ResponseEntity.status(status).body(Map.of(
                "error", error.code().orElse("MODERATION_REJECTED"),
                "message", error.getMessage()));
    }
}
