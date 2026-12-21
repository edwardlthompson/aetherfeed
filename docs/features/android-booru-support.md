# Booru Support (Android)

## Overview
Enable real board queries for Safebooru (Gelbooru API) and Konachan/Moebooru-style boards via `GenericBooruAdapter`.

## Status
✅ **Complete** - Code + Unit tests verified

## Files Modified
- `examples/android/app/src/main/java/org/aetherfeed/app/booru/GenericBooruAdapter.kt` - URL builders for Gelbooru and Moebooru APIs
- `examples/android/app/src/main/java/org/aetherfeed/app/booru/LibraryBooruRepository.kt` - Handle all three source kinds, merge default tags
- `examples/android/app/src/test/java/org/aetherfeed/app/booru/GenericBooruAdapterTest.kt` - Test URL builders and JSON parsing
- `examples/android/app/src/main/java/org/aetherfeed/app/booru/BooruApi.kt` - Added `defaultTags` parameter to `BooruSource`

## Test Results
```
:app:testDebugUnitTest --tests "org.aetherfeed.app.booru.*"
BUILD SUCCESSFUL in 12s
All booru tests pass (DanbooruAdapterTest, GenericBooruAdapterTest, LibraryBooruRepositoryTest)
```

## Implementation Details

### URL Builders
**Gelbooru API (Safebooru, Danbooru mirror):**
- Endpoint: `/index.php?page=dapi&s=post&q=index&json=1`
- Query params: `limit`, `pid` (page-1), `tags` (space-separated)
- Example: `https://safebooru.org/index.php?page=dapi&s=post&q=index&json=1&limit=20&pid=0&tags=cat+safe`

**Moebooru API (Konachan, Gelbooru fork):**
- Endpoint: `/post.json`
- Query params: `limit`, `page`, `tags` (space-separated)
- Example: `https://konachan.net/post.json?limit=20&page=1&tags=rating:safe`

### Default Tags
`BooruSource.defaultTags` merged in front of query tags without duplicates. Allows boards to enforce SFW by default:
```kotlin
BooruSource(
    id = "safebooru",
    baseUrl = "https://safebooru.org",
    kind = BooruSourceKind.Gelbooru,
    defaultTags = listOf("rating:safe")  // Always prepend
)
```

### Adapter Registration
```kotlin
adapters = mapOf(
    BooruSourceKind.Danbooru to DanbooruAdapter(),
    BooruSourceKind.Gelbooru to GenericBooruAdapter(),
    BooruSourceKind.Generic to GenericBooruAdapter(),
)
```

## Live Endpoints Tested
- **Safebooru (Gelbooru):** https://safebooru.org/index.php?page=dapi&s=post&q=index&json=1&limit=2
  - Returns: `[{"preview_url":"https:\/\/safebooru.org\/thumbnails\/610\/thumbnail_7a3d.jpg","file_url":"https:\/\/safebooru.org\/images\/610\/7a3d.jpg","id":7427668,"tags":"1girl blush smile snow tree","rating":"general", ...}]`
- **Konachan (Moebooru):** https://konachan.net/post.json?limit=2&tags=rating:safe
  - Returns: `[{"id":411990,"tags":"tagme","file_url":"https://konachan.net/...","preview_url":"https://konachan.net/data/preview/79/da/79da....jpg", ...}]`

## Next Steps (Smoke Test)
1. Wire booru tab in `AetherFeedScreen` to use real `LibraryBooruRepository` with preconfigured Safebooru/Konachan sources
2. Smoke test on Android device: verify real posts load, favorites save to `LibraryRepository`
3. Add image viewer screen for full-size `file_url` display

## Notes
- No new dependencies added
- All parsing logic is pure Kotlin/Java, no Android framework imports in adapters
- Tests use inline JSON fixtures matching live board responses

## Acceptance criteria

- ✅ Safebooru (Gelbooru API) and Konachan (Moebooru) queries build correct URLs and parse JSON responses
- ✅ `BooruSource.defaultTags` are merged in front of query tags without duplicates
- ✅ Offline/error behavior: adapter failures surface as errors without crashing the booru screen

## Smoke scenario

1. _Given_ the Android app is running with the preconfigured Safebooru and Konachan sources
2. _When_ the user opens the booru tab and runs a search
3. _Then_ real post thumbnails load without logcat errors

## Container map

| Layer | Path |
|-------|------|
| Logic | `examples/android/app/src/main/java/org/aetherfeed/app/booru/` |
| View | `examples/android/app/src/main/java/org/aetherfeed/app/ui/booru/BooruScreen.kt` |
| Tests | `examples/android/app/src/test/java/org/aetherfeed/app/booru/` |

## Tests

- Automated: yes — `GenericBooruAdapterTest`, `DanbooruAdapterTest`, `LibraryBooruRepositoryTest` (inline JSON fixtures).

## Fallback validation

```bash
bash scripts/feature-gate.sh --stack multi
cd examples/android && ./gradlew :app:testDebugUnitTest --tests "org.aetherfeed.app.booru.*"
```
