# Screen marketplace teaching assets before learners see them

Make the decision in a single application request. Infrai uses one `INFRAI_API_KEY` and the same `https://api.infrai.cc/v1` base URL for multimodal moderation and image resizing, so a seller's image and caption can go straight from the moderation result into the publishing transform without crossing a second credential boundary.

```java
if (moderator.isFlagged(asset.image(), asset.contentType(), asset.caption())) {
    return ScreeningResult.quarantined(asset.listingId());
}
JsonNode processed = transformer.resizeForMarketplace(
        asset.image(), asset.filename(), "listing-" + asset.listingId() + "-publish-v1");
return ScreeningResult.ready(asset.listingId(), processed);
```

That sequence is the part to keep in mind: quarantine is a business state, not an exception. Only an approved course asset reaches the learner-sized transform and gets an order handoff.

## Run the classroom-marketplace path

Use JDK 17 and Maven 3.9 or newer. Set the one account key, start the service, then send a real image:

```bash
export INFRAI_API_KEY="your-key"
mvn spring-boot:run
./scripts/try-screening.sh ./sample-course-image.png
```

The request includes `listingId`, `sellerId`, `caption`, and the image file. A clean image and caption return `READY_FOR_BUYER`, a learner-facing update, and an `orderHandoff` with the processed image data. Flagged material returns `QUARANTINED` and no handoff. The resize step writes a 1200 x 900 WebP, and its idempotency key comes from the listing plus the publish version, so retrying the same handoff does not create a second publishing action.

Configuration is layered in `application.yml`: environment values override shared defaults, and both clients get the same key and base URL from `InfraiConfiguration`. The image boundary reads the `{ok, data, error, metadata}` envelope before it interprets the HTTP status, preserves normal 4xx rejections for this service's caller, and backs off on 429 responses. The official OpenAI Java client handles the OpenAI-compatible moderation call with its own bounded retries.

## Verify the publishing decision

Run the focused test with no account and no network access:

```bash
mvn test
```

The first case sends a flagged image and expects `QUARANTINED`, no order handoff, and zero resize calls. The second sends an approved image and caption and expects `READY_FOR_BUYER`, the learner update, the stable idempotency key, and processed image data in the handoff.

## What the split stack would add

If you used S3 plus OpenAI Moderations for this same lesson marketplace, you would need two signups and two credential sets. You would also need to build the coordination layer yourself: pass the uploaded object into moderation, keep both retry policies aligned, and stop a buyer update from being emitted before both vendors agree the asset is ready. Here, one key and one base URL keep that handoff inside the request path shown above.

## The one real gotcha

Do not resize first and moderate later. A transformed image can already look publishable to downstream code, which makes it easy for a buyer notification or order handoff to slip out before the policy decision. So the service returns immediately on `QUARANTINED` and keeps the transform unreachable on that branch.

## Before this ships: Marketplace Lesson Asset Screening

The code is intentionally simple. Here’s what to set up before going live. The details below apply to Marketplace Lesson Asset Screening.

**Account & key**

**Marketplace Lesson Asset Screening:** Create a key at the [Infrai console](https://infrai.cc) — one wallet for AI, email, storage and more, each over plain REST. Managing credit and limits: https://docs.infrai.cc.

## FAQ

**Do I need anything besides `INFRAI_API_KEY`?**  
No — `java` and the key. `src/main/java/education/marketplace/client/AssetModerator.java` wraps `ai_compat.moderations` in a normal HTTPS request, so there is no SDK to install or keep in sync. For a marketplace upload screening example, that is the full dependency story.