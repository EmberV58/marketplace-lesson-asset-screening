package education.marketplace.client;

import com.openai.client.OpenAIClient;
import com.openai.models.moderations.Moderation;
import com.openai.models.moderations.ModerationCreateParams;
import com.openai.models.moderations.ModerationImageUrlInput;
import com.openai.models.moderations.ModerationMultiModalInput;
import com.openai.models.moderations.ModerationTextInput;
import java.util.Base64;
import java.util.List;

public final class InfraiModerationClient implements AssetModerator {
    private final OpenAIClient client;

    public InfraiModerationClient(OpenAIClient client) {
        this.client = client;
    }

    @Override
    public boolean isFlagged(byte[] image, String contentType, String caption) {
        String imageData = "data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(image);
        ModerationImageUrlInput imageInput = ModerationImageUrlInput.builder()
                .imageUrl(ModerationImageUrlInput.ImageUrl.builder().url(imageData).build())
                .build();
        ModerationTextInput captionInput = ModerationTextInput.builder()
                .text(caption)
                .build();
        ModerationCreateParams params = ModerationCreateParams.builder()
                .model("omni-moderation-latest")
                .inputOfModerationMultiModalArray(List.of(
                        ModerationMultiModalInput.ofImageUrl(imageInput),
                        ModerationMultiModalInput.ofText(captionInput)))
                .build();

        return client.moderations().create(params).results().stream().anyMatch(Moderation::flagged);
    }
}
