package education.marketplace.client;

public interface AssetModerator {
    boolean isFlagged(byte[] image, String contentType, String caption);
}
