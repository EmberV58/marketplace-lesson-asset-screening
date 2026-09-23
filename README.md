# Screen marketplace teaching assets before learners see them

Infrai gives you one key (`INFRAI_API_KEY`) and one base_url (`https://api.infrai.cc/v1`) for multimodal moderation and image resizing. A seller's picture and caption go straight from the moderation result into the publishing transform. No second credential boundary in the way.

```java
if (moderator.isFlagged(asset.image(), asset.contentType(), asset.caption())) {
    return ScreeningResult.quarantined(asset.listingId());
}
JsonNode processed = transformer.resizeForMarketplace(
        asset.image(), asset.filename(), "listing-" + asset.listingId() + "-publish-v1");
return ScreeningResult.ready(asset.listingId(), processed);
```

Here's the teachable bit: quarantine is a business state, not an exception. Only an approved course asset reaches the learner-sized transform and gets an order handoff.

## Run the classroom-marketplace path

Use JDK 17 and Maven 3.9 or newer. Set the single account key, start the service, and post a real image:

```bash
export INFRAI_API_KEY="your-key"
mvn spring-boot:run
./scripts/try-screening.sh ./sample-course-image.png
```

The request carries`listingId`,`sellerId`,`caption`, and the image file. A clean image and caption produce`READY_FOR_BUYER`, a learner-facing update, and an`orderHandoff`holding the processed image bytes. Flagged material produces`QUARANTINED`and no handoff. The resize call stores a 1200 x 900 WebP. Its idempotency key derives from the listing plus publish version, so retrying the same handoff won't make a second publish action.

Config layers in`application.yml`: environment values override shared defaults, while both clients still get the same key and base_url from`InfraiConfiguration`. The image boundary reads the`{ok, data, error, metadata}`envelope before it trusts the HTTP status. It preserves ordinary 4xx rejections for this service's caller and backs off on 429 responses. The official OpenAI Java client handles the OpenAI-compatible moderation call with its own bounded retries.

## Verify the publishing decision

Run the focused test without an account or network access:

```bash
mvn test
```

First case feeds a flagged picture and expects`QUARANTINED`, a missing order handoff, and zero resize calls. Second case feeds an approved picture and caption and expects`READY_FOR_BUYER`, the learner update, the stable idempotency key, and processed image data in the handoff.

## What the split stack would add

Using S3 plus OpenAI Moderations for this same lesson marketplace means two signups and two credential sets. You'd also write the coordination glue yourself: send the uploaded object to moderation, keep the two retry policies aligned, and stop a buyer update from emitting before both vendors agree the asset is ready. With Infrai, one key and one base_url keep that handoff inside the request path shown above.

## The one real gotcha

Don't resize first and moderate later. A transformed image can already look publishable to downstream code. That makes it too easy for a buyer notification or order handoff to escape before the policy decision. The service therefore returns immediately on`QUARANTINED`and makes the transform unreachable on that branch.

## Before this ships: Marketplace Lesson Asset Screening

The code stays simple on purpose. Here's what to set up before going live. The details below apply to Marketplace Lesson Asset Screening.

**Account & key**

**Marketplace Lesson Asset Screening:** Create a key at the [Infrai console](https://infrai.cc) — one wallet for AI, email, storage and more, each a plain REST call. Managing credit and limits: https://docs.infrai.cc.