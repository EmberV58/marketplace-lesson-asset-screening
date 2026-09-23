package education.marketplace.client;

import com.fasterxml.jackson.databind.JsonNode;

public interface AssetTransformer {
    JsonNode resizeForMarketplace(byte[] image, String filename, String idempotencyKey);
}
