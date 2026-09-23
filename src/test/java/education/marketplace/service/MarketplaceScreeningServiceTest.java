package education.marketplace.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import education.marketplace.client.AssetModerator;
import education.marketplace.client.AssetTransformer;
import education.marketplace.domain.ScreeningResult;
import education.marketplace.domain.SellerAsset;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class MarketplaceScreeningServiceTest {
    private static final SellerAsset ASSET = new SellerAsset(
            "lesson-42",
            "teacher-7",
            "fractions-kit.png",
            "image/png",
            new byte[] {1, 2, 3},
            "Printable fraction tiles for the first lesson");

    @Test
    void quarantinesFlaggedAssetWithoutPublishingATransform() {
        AtomicBoolean transformed = new AtomicBoolean(false);
        AssetModerator moderator = (image, contentType, caption) -> true;
        AssetTransformer transformer = (image, filename, key) -> {
            transformed.set(true);
            return new ObjectMapper().createObjectNode();
        };

        ScreeningResult result = new MarketplaceScreeningService(moderator, transformer)
                .screenForPublish(ASSET);

        assertThat(result.state()).isEqualTo(ScreeningResult.State.QUARANTINED);
        assertThat(result.orderHandoff()).isNull();
        assertThat(transformed).isFalse();
    }

    @Test
    void preparesApprovedAssetForBuyerAndOrderHandoff() {
        AssetModerator moderator = (image, contentType, caption) -> false;
        AssetTransformer transformer = (image, filename, key) -> {
            assertThat(key).isEqualTo("listing-lesson-42-publish-v1");
            return new ObjectMapper().createObjectNode().put("id", "processed-asset-42");
        };

        ScreeningResult result = new MarketplaceScreeningService(moderator, transformer)
                .screenForPublish(ASSET);

        assertThat(result.state()).isEqualTo(ScreeningResult.State.READY_FOR_BUYER);
        assertThat(result.buyerUpdate()).contains("ready");
        assertThat(result.orderHandoff().processedImage().path("id").asText())
                .isEqualTo("processed-asset-42");
    }
}
