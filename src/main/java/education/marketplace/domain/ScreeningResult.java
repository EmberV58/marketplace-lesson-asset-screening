package education.marketplace.domain;

import com.fasterxml.jackson.databind.JsonNode;

public record ScreeningResult(
        String listingId,
        State state,
        String buyerUpdate,
        OrderHandoff orderHandoff) {

    public enum State {
        QUARANTINED,
        READY_FOR_BUYER
    }

    public record OrderHandoff(String listingId, JsonNode processedImage) {}

    public static ScreeningResult quarantined(String listingId) {
        return new ScreeningResult(
                listingId,
                State.QUARANTINED,
                "Asset held for instructor review",
                null);
    }

    public static ScreeningResult ready(String listingId, JsonNode processedImage) {
        return new ScreeningResult(
                listingId,
                State.READY_FOR_BUYER,
                "Course asset is ready for the learner",
                new OrderHandoff(listingId, processedImage));
    }
}
