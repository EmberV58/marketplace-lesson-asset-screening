package education.marketplace.web;

import education.marketplace.domain.ScreeningResult;
import education.marketplace.domain.SellerAsset;
import education.marketplace.service.MarketplaceScreeningService;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/marketplace/assets")
public final class MarketplaceAssetController {
    private final MarketplaceScreeningService screening;

    public MarketplaceAssetController(MarketplaceScreeningService screening) {
        this.screening = screening;
    }

    @PostMapping(value = "/screen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ScreeningResult screen(
            @RequestParam String listingId,
            @RequestParam String sellerId,
            @RequestParam String caption,
            @RequestParam MultipartFile image) throws IOException {
        SellerAsset asset = new SellerAsset(
                listingId,
                sellerId,
                image.getOriginalFilename() == null ? "asset" : image.getOriginalFilename(),
                image.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE : image.getContentType(),
                image.getBytes(),
                caption);
        return screening.screenForPublish(asset);
    }
}
