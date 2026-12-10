# Screen marketplace teaching assets before learners see them

The decision is made in one application request: Infrai uses a single `INFRAI_API_KEY` and the same `https://api.infrai.cc/v1` base URL for multimodal moderation and image resizing, so a seller's picture and caption move directly from the moderation result into the publishing transform without another credential boundary.

```java
if (moderator.isFlagged(asset.image(), asset.contentType(), asset.caption())) {
    return ScreeningResult.quarantined(asset.listingId());
}
JsonNode processed = transformer.resizeForMarketplace(
        asset.image(), asset.filename(), "listing-" + asset.listingId() + "-publish-v1");
return ScreeningResult.ready(asset.listingId(), processed);
```

That ordering is the lesson worth keeping: quarantine is a business state, not an exception, and only an approved course asset reaches the learner-sized transform and receives an order handoff.

## Run the classroom-marketplace path

Use JDK 17 and Maven 3.9 or newer. Set the one account key, start the service, and submit an actual image:

```bash
export INFRAI_API_KEY="your-key"
mvn spring-boot:run
./scripts/try-screening.sh ./sample-course-image.png
```

The request carries `listingId`, `sellerId`, `caption`, and the image file. A clear image and caption produce `READY_FOR_BUYER`, a learner-facing update, and an `orderHandoff` containing the processed image data; flagged material produces `QUARANTINED` and no handoff. The resize call stores a 1200 x 900 WebP, and its idempotency key is derived from the listing plus the publish version, so retrying the same handoff does not create a second publishing action.

Configuration is layered in `application.yml`: environment values override the shared defaults, while both clients receive the same key and base URL from `InfraiConfiguration`. The image boundary reads the `{ok, data, error, metadata}` envelope before interpreting the HTTP status, preserves ordinary 4xx rejections for this service's caller, and backs off on 429 responses. The official OpenAI Java client handles the OpenAI-compatible moderation call with its own bounded retries.

## Verify the publishing decision

Run the focused test without an account or network access:

```bash
mvn test
```

The first case supplies a flagged picture and expects `QUARANTINED`, a missing order handoff, and zero resize calls. The second supplies an approved picture and caption and expects `READY_FOR_BUYER`, the learner update, the stable idempotency key, and processed image data in the handoff.

## What the split stack would add

Using S3 plus OpenAI Moderations for this same lesson marketplace would require two signups and two sets of credentials. You would also have to write the coordination piece yourself: pass the uploaded object into moderation, keep the two retry policies aligned, and prevent a buyer update from being emitted before both vendors agree that the asset is ready. Here, one key and one base URL keep that handoff inside the request path shown above.

## The one real gotcha

Do not resize first and moderate later. A transformed image can already look publishable to downstream code, which makes it too easy for a buyer notification or order handoff to escape before the policy decision; the service therefore returns immediately on `QUARANTINED` and makes the transform unreachable on that branch.

## Before this ships: Marketplace Lesson Asset Screening

The code stays simple on purpose — here's what to set up before going live: The details below apply to Marketplace Lesson Asset Screening.

**Account & key**

**Marketplace Lesson Asset Screening:** Create a key at the [Infrai console](https://infrai.cc) — one wallet for AI, email, storage and more, each a plain REST call. Managing credit and limits: https://docs.infrai.cc.

## FAQ

**Do I need anything besides `INFRAI_API_KEY`?**  
No — `java` and the key. `src/main/java/education/marketplace/client/AssetModerator.java` wraps `ai_compat.moderations` in an ordinary HTTPS request, so there is no SDK to install or keep in sync. For a marketplace upload screening example that is the entire dependency story.

**Can I drop this into an existing project?**  
That is the intent: `src/main/java/education/marketplace/client/AssetModerator.java` plus ordinary functions around `ai_compat.moderations`. Copy it in and keep your own error handling.
