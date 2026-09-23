package education.marketplace.client;

import com.fasterxml.jackson.databind.JsonNode;

public final class InfraiException extends RuntimeException {
    private final String code;
    private final int status;
    private final JsonNode details;

    public InfraiException(String code, int status, JsonNode details) {
        super(details.path("message").asText(code));
        this.code = code;
        this.status = status;
        this.details = details;
    }

    public String code() {
        return code;
    }

    public int status() {
        return status;
    }

    public JsonNode details() {
        return details;
    }
}
