package education.marketplace.domain;

import java.util.Objects;

public record SellerAsset(
        String listingId,
        String sellerId,
        String filename,
        String contentType,
        byte[] image,
        String caption) {
    public SellerAsset {
        Objects.requireNonNull(listingId, "listingId");
        Objects.requireNonNull(sellerId, "sellerId");
        Objects.requireNonNull(filename, "filename");
        Objects.requireNonNull(contentType, "contentType");
        Objects.requireNonNull(image, "image");
        Objects.requireNonNull(caption, "caption");
        image = image.clone();
    }

    @Override
    public byte[] image() {
        return image.clone();
    }
}
