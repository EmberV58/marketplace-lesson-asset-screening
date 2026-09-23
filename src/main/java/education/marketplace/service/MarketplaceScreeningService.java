package education.marketplace.service;

import com.fasterxml.jackson.databind.JsonNode;
import education.marketplace.client.AssetModerator;
import education.marketplace.client.AssetTransformer;
import education.marketplace.domain.ScreeningResult;
import education.marketplace.domain.SellerAsset;
import org.springframework.stereotype.Service;

@Service
public final class MarketplaceScreeningService {
    private final AssetModerator moderator;
    private final AssetTransformer transformer;

    public MarketplaceScreeningService(AssetModerator moderator, AssetTransformer transformer) {
        this.moderator = moderator;
        this.transformer = transformer;
    }

    public ScreeningResult screenForPublish(SellerAsset asset) {
        if (moderator.isFlagged(asset.image(), asset.contentType(), asset.caption())) {
            return ScreeningResult.quarantined(asset.listingId());
        }

        String idempotencyKey = "listing-" + asset.listingId() + "-publish-v1";
        JsonNode processed = transformer.resizeForMarketplace(asset.image(), asset.filename(), idempotencyKey);
        return ScreeningResult.ready(asset.listingId(), processed);
    }
}
