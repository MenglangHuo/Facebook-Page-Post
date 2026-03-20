# Facebook Page Poster

A production-ready Spring Boot REST API for publishing content to a **Facebook Page** via the **Meta Graph API v21.0**.

Supports text posts, link previews, YouTube embeds, single photos, photo albums/carousels, videos, and Reels — with **optional scheduling** for every type.

---

## Table of Contents

- [Tech Stack](#tech-stack)
- [Prerequisites](#prerequisites)
- [How to Run](#how-to-run)
- [Environment Variables](#environment-variables)
- [API Overview](#api-overview)
- [Swagger UI](#swagger-ui)
- [cURL Examples](#curl-examples)
- [Scheduling Posts](#scheduling-posts)
- [File Size Limits](#file-size-limits)
- [Project Structure](#project-structure)

---

## Tech Stack

| Component       | Version / Details                        |
|-----------------|------------------------------------------|
| Java            | 21 (LTS)                                 |
| Spring Boot     | 3.4.3                                    |
| Build Tool      | Gradle                                   |
| HTTP Client     | Spring 6 `RestClient` (synchronous)      |
| Graph API       | Meta Graph API **v21.0**                 |
| Docs            | SpringDoc OpenAPI 3 / Swagger UI 2.8.6   |
| Lombok          | Latest via Spring Boot BOM               |
| Logging         | SLF4J + Logback (with rolling file)      |

---

## Prerequisites

1. **JDK 21+** installed (`java -version`)
2. A **Facebook Page** you manage
3. A **Page Access Token** with these permissions:
   - `pages_manage_posts`
   - `pages_read_engagement`
   - `publish_video` (for video/reels)

   Generate a permanent token via the [Meta Graph API Explorer](https://developers.facebook.com/tools/explorer/).

---

## How to Run

### 1. Clone and enter the project

```bash
git clone <repo-url>
cd facebook-page-poster
```

### 2. Set environment variables

```bash
export FACEBOOK_PAGE_ID=your_numeric_page_id
export FACEBOOK_PAGE_ACCESS_TOKEN=your_permanent_page_access_token
```

### 3. Build and run

```bash
# Using the Gradle wrapper
./gradlew bootRun

# Or build a JAR first
./gradlew build
java -jar build/libs/facebook-page-poster-1.0.0.jar
```

The server starts on **http://localhost:8080**.

### 4. Run tests

```bash
./gradlew test
```

---

## Environment Variables

| Variable                      | Required | Description                                          |
|-------------------------------|----------|------------------------------------------------------|
| `FACEBOOK_PAGE_ID`            | ✅ Yes   | Your Facebook Page numeric ID (e.g. `123456789012`)  |
| `FACEBOOK_PAGE_ACCESS_TOKEN`  | ✅ Yes   | Permanent Page Access Token with post permissions    |

You can also edit `src/main/resources/application.yml` directly for local testing:

```yaml
facebook:
  page:
    id: 123456789012
    access-token: EAAxxxxxxx...
```

---

## API Overview

| Method | Endpoint                             | Description                       |
|--------|--------------------------------------|-----------------------------------|
| POST   | `/api/facebook/posts/text-link`      | Text or text+link post            |
| POST   | `/api/facebook/posts/youtube`        | YouTube video embed post          |
| POST   | `/api/facebook/posts/photo`          | Single photo post                 |
| POST   | `/api/facebook/posts/multi-photo`    | Photo album / carousel (≤10 photos)|
| POST   | `/api/facebook/posts/video`          | Video post                        |
| POST   | `/api/facebook/posts/reel`           | Facebook Reel                     |

All endpoints return:

```json
{
  "postId": "123456789_987654321",
  "success": true,
  "url": "https://www.facebook.com/permalink.php?story_fbid=...",
  "message": "Post published successfully",
  "scheduled": false
}
```

---

## Swagger UI

After starting the application, visit:

**👉 http://localhost:8080/swagger-ui.html**

OpenAPI JSON: http://localhost:8080/v3/api-docs

---

## cURL Examples

> **Replace** `YOUR_HOST` (default `localhost:8080`) in all examples below.

---

### 1. Text / Link Post

```bash
curl -X POST http://localhost:8080/api/facebook/posts/text-link \
  -H "Content-Type: application/json" \
  -d '{
    "message": "Hello from the Facebook Page Poster API! 🚀",
    "link": "https://example.com/article"
  }'
```

**With scheduling:**

```bash
curl -X POST http://localhost:8080/api/facebook/posts/text-link \
  -H "Content-Type: application/json" \
  -d '{
    "message": "Scheduled post coming soon!",
    "link": "https://example.com",
    "scheduledPublishTime": "2026-04-01T10:00:00Z"
  }'
```

---

### 2. YouTube Embed Post

```bash
curl -X POST http://localhost:8080/api/facebook/posts/youtube \
  -H "Content-Type: application/json" \
  -d '{
    "message": "Watch this amazing video! 🎬",
    "link": "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
  }'
```

**With scheduling:**

```bash
curl -X POST http://localhost:8080/api/facebook/posts/youtube \
  -H "Content-Type: application/json" \
  -d '{
    "message": "Our product launch video — goes live tomorrow!",
    "link": "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
    "scheduledPublishTime": "2026-04-02T09:00:00Z"
  }'
```

---

### 3. Single Photo Post

**With a binary file:**

```bash
curl -X POST http://localhost:8080/api/facebook/posts/photo \
  -F "image=@/path/to/photo.jpg" \
  -F "message=Beautiful sunset today! 🌅" \
  -F "link=https://example.com"
```

**With a public image URL:**

```bash
curl -X POST http://localhost:8080/api/facebook/posts/photo \
  -F "photoUrl=https://example.com/photo.jpg" \
  -F "message=Check out this photo!"
```

**With scheduling:**

```bash
curl -X POST http://localhost:8080/api/facebook/posts/photo \
  -F "image=@/path/to/photo.jpg" \
  -F "message=Coming soon!" \
  -F "scheduledPublishTime=2026-04-01T10:00:00Z"
```

---

### 4. Multi-Photo Album / Carousel (up to 10 photos)

**With binary files:**

```bash
curl -X POST http://localhost:8080/api/facebook/posts/multi-photo \
  -F "images=@/path/to/photo1.jpg" \
  -F "images=@/path/to/photo2.jpg" \
  -F "images=@/path/to/photo3.jpg" \
  -F "message=Photos from our team event! 🎉"
```

**With public URLs:**

```bash
curl -X POST http://localhost:8080/api/facebook/posts/multi-photo \
  -F "photoUrls=https://example.com/photo1.jpg" \
  -F "photoUrls=https://example.com/photo2.jpg" \
  -F "message=Our new product lineup!"
```

**With scheduling:**

```bash
curl -X POST http://localhost:8080/api/facebook/posts/multi-photo \
  -F "images=@/path/to/photo1.jpg" \
  -F "images=@/path/to/photo2.jpg" \
  -F "message=Dropping tomorrow! 👀" \
  -F "scheduledPublishTime=2026-04-01T10:00:00Z"
```

---

### 5. Video Post

**With a binary file:**

```bash
curl -X POST http://localhost:8080/api/facebook/posts/video \
  -F "video=@/path/to/video.mp4" \
  -F "title=Product Demo — Spring 2026" \
  -F "description=Watch our latest product demo showcasing all new features."
```

**With a public video URL:**

```bash
curl -X POST http://localhost:8080/api/facebook/posts/video \
  -F "videoUrl=https://example.com/demo.mp4" \
  -F "title=Product Demo" \
  -F "description=Our Spring 2026 product launch."
```

**With scheduling:**

```bash
curl -X POST http://localhost:8080/api/facebook/posts/video \
  -F "video=@/path/to/video.mp4" \
  -F "title=Scheduled Video" \
  -F "description=This video will go live on April 1st!" \
  -F "scheduledPublishTime=2026-04-01T10:00:00Z"
```

---

### 6. Facebook Reel

**With a public video URL (remote URL flow):**

```bash
curl -X POST http://localhost:8080/api/facebook/posts/reel \
  -F "videoUrl=https://example.com/reel.mp4" \
  -F "caption=Behind the scenes at our office 🎬 #BTS #Tech"
```

**With a binary file (single-chunk, ≤100 MB):**

```bash
curl -X POST http://localhost:8080/api/facebook/posts/reel \
  -F "video=@/path/to/reel.mp4" \
  -F "caption=Check out our new feature! 🚀"
```

**With scheduling:**

```bash
curl -X POST http://localhost:8080/api/facebook/posts/reel \
  -F "videoUrl=https://example.com/reel.mp4" \
  -F "caption=Dropping tomorrow! Stay tuned 👀" \
  -F "scheduledPublishTime=2026-04-01T10:00:00Z"
```

---

## Scheduling Posts

All endpoints accept an optional `scheduledPublishTime` field:

- **Format:** ISO 8601 UTC, e.g. `"2026-04-01T10:00:00Z"` or `"2026-04-01T12:00:00+02:00"`
- **Minimum lead time:** At least 10 minutes in the future (Facebook requirement)
- **Maximum lead time:** No more than 6 months in the future (Facebook requirement)
- **Effect:** Sets `published=false` and `scheduled_publish_time` in the Graph API call

When a post is scheduled, the response will have `"scheduled": true` and no `url`.

---

## File Size Limits

Configured in `application.yml`:

| Content Type | Max Size |
|--------------|----------|
| Photos       | 50 MB    |
| Videos       | 500 MB   |
| Reels        | 100 MB (single-chunk); larger files need chunked upload |

---

## Project Structure

```
facebook-page-poster/
├── build.gradle
├── settings.gradle
├── README.md
└── src/
    ├── main/
    │   ├── java/com/facebook/poster/
    │   │   ├── FacebookPagePosterApplication.java   # Entry point
    │   │   ├── config/
    │   │   │   ├── FacebookProperties.java          # @ConfigurationProperties binding
    │   │   │   ├── RestClientConfig.java            # RestClient beans
    │   │   │   ├── JacksonConfig.java               # ObjectMapper
    │   │   │   └── OpenApiConfig.java               # Swagger/OpenAPI setup
    │   │   ├── controller/
    │   │   │   └── FacebookPostController.java      # All 6 REST endpoints
    │   │   ├── service/
    │   │   │   ├── TextPostService.java             # Text + YouTube posts
    │   │   │   ├── PhotoPostService.java            # Single + multi-photo posts
    │   │   │   ├── VideoPostService.java            # Video posts
    │   │   │   └── ReelPostService.java             # Reel posts
    │   │   ├── client/
    │   │   │   └── FacebookGraphClient.java         # Low-level Graph API HTTP client
    │   │   ├── dto/
    │   │   │   ├── request/
    │   │   │   │   ├── TextLinkRequest.java
    │   │   │   │   ├── PhotoRequest.java
    │   │   │   │   ├── MultiPhotoRequest.java
    │   │   │   │   ├── VideoRequest.java
    │   │   │   │   └── ReelRequest.java
    │   │   │   └── response/
    │   │   │       └── PostResponse.java
    │   │   ├── exception/
    │   │   │   ├── FacebookApiException.java
    │   │   │   └── GlobalExceptionHandler.java
    │   │   └── util/
    │   │       └── ScheduleUtil.java                # ISO 8601 → Unix epoch converter
    │   └── resources/
    │       ├── application.yml
    │       └── logback-spring.xml
    └── test/
        └── java/com/facebook/poster/
            ├── FacebookPagePosterApplicationTest.java
            └── util/
                └── ScheduleUtilTest.java
```

---

## Troubleshooting

| Error | Cause | Fix |
|-------|-------|-----|
| `facebook.page.id must not be blank` | Env variable not set | Export `FACEBOOK_PAGE_ID` |
| `OAuthException (code=190)` | Invalid/expired token | Regenerate the Page Access Token |
| `OAuthException (code=200)` | Missing permissions | Add `pages_manage_posts` to your app |
| `413 Payload Too Large` | File exceeds configured limit | Check `spring.servlet.multipart.max-file-size` |
| `scheduledPublishTime` rejected | Time < 10 min in future | Use a datetime at least 10 minutes ahead |

---

## Meta Graph API Reference

- [Page Feed Post](https://developers.facebook.com/docs/graph-api/reference/page/feed)
- [Page Photos](https://developers.facebook.com/docs/graph-api/reference/page/photos)
- [Page Videos](https://developers.facebook.com/docs/graph-api/reference/page/videos)
- [Video Reels Publishing](https://developers.facebook.com/docs/video-api/guides/reels-publishing)
- [Scheduled Posts](https://developers.facebook.com/docs/pages/publishing#scheduled-posts)
