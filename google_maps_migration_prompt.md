# Task: Replace the free map with Google Maps + add a "Find water places & reviews" button (Places API New)

You are working in an existing Android project (Kotlin + Java). Replace the current free/open-source map implementation with Google Maps, remove the old one completely, and add a button that manually fetches Google reviews for water-related places (lakes, rivers, ponds, reservoirs) in the visible map area.

## Context

- The app currently uses a free map library (likely OSMDroid / OpenStreetMap, MapLibre or similar). Identify exactly which one by inspecting `build.gradle(.kts)`, `settings.gradle`, `AndroidManifest.xml`, layouts and source code.
- Language mix is Kotlin + Java. Keep the existing language and code style per file; write new code in Kotlin unless the file is Java.
- Google Cloud project is ready. Enabled APIs: **Maps SDK for Android** and **Places API (New)**.
- I already have an API key. It must go into `local.properties` as `MAPS_API_KEY=...` (I will paste it myself). Never hardcode it, never commit it, never print or log it.

## Workflow (work in this order, report briefly after each step)

### 1. ANALYZE
List every file that touches the old map: dependencies, layouts, activities/fragments, markers, overlays, polylines, tile sources, permissions, ProGuard rules, caches, init code (e.g. `Configuration.getInstance().load(...)`). Show me the list and a short migration plan **before editing**.

### 2. Branch
Create a git branch `feature/google-maps` and work there. Make small, logical commits with clear messages.

### 3. REMOVE the old map completely
Dependencies, imports, layout views, init code, user-agent/tile config, unused permissions/resources/ProGuard rules, dead classes. Nothing from the old library may remain.

### 4. ADD Google Maps
- Dependencies: `com.google.android.gms:play-services-maps` and `play-services-location` (latest stable). If the project uses Compose, use `maps-compose` instead of the fragment.
- Add the Secrets Gradle Plugin (`com.google.android.libraries.mapsplatform.secrets-gradle-plugin`):
  - key in `local.properties` as `MAPS_API_KEY`;
  - committed `local.defaults.properties` with a placeholder value;
  - in `AndroidManifest.xml`: `<meta-data android:name="com.google.android.geo.API_KEY" android:value="${MAPS_API_KEY}" />`;
  - make sure `local.properties` is in `.gitignore`.
- Permissions: `INTERNET`, `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION` with a proper runtime permission flow.
- Map screen with `SupportMapFragment` (or `MapView` / `GoogleMap` composable), lifecycle handled correctly, "my location" layer enabled after permission is granted.

### 5. MIGRATE existing map features
Markers (custom icons, info windows), polylines/polygons, camera movement/zoom, click listeners, clustering if it existed (use `maps-utils`). Keep behaviour identical to the old map.

### 6. NEW FEATURE: "Find water places" button (Places API New)

**UI**
- A button (e.g. FAB or a button over the map) labelled "Find water places" / "Знайти водойми".
- Requests are **manual only**: nothing is sent on map move, on screen open or automatically. One tap = one search.
- While loading: disable the button and show a progress indicator. Ignore repeated taps while a request is in flight (debounce).

**Search logic**
- Use the **Places SDK for Android (New)**: `com.google.android.libraries.places:places` (latest stable), initialize with `Places.initializeWithNewPlacesApiEnabled(context, apiKey)`, and use `SearchByTextRequest`. If the SDK is not suitable, fall back to the REST endpoint `POST https://places.googleapis.com/v1/places:searchText` (OkHttp/Retrofit) with the `X-Goog-Api-Key` and `X-Goog-FieldMask` headers.
- Restrict results to the **currently visible map area**: take `googleMap.projection.visibleRegion.latLngBounds` and use it as `locationRestriction` (rectangle).
- Run several text queries for the same area and merge/deduplicate results by `place.id`: `lake`, `river`, `pond`, `reservoir` (also add Ukrainian: `озеро`, `річка`, `ставок`, `водосховище`). Keep the query list in one constant so I can edit it.
- Note: Places API does not have a searchable "lake/river" place type, so do not rely on `includedTypes` for this; use text queries.
- Request only the fields needed, via field mask / `Place.Field`:
  `id, displayName, location, formattedAddress, rating, userRatingCount, reviews, googleMapsUri`.
  Do not request extra fields (the `reviews` field raises the billing tier, so keep everything else minimal).
- `languageCode`: use the device language (fallback `uk`/`en`).

**Showing results**
- Add a marker for every found place (clear the previous search markers first, keep other markers).
- On marker tap, show a bottom sheet (or info window) with: place name, address, rating + number of ratings, and the list of reviews returned by Google (author name, rating, relative publish time, review text), plus a button/link "Open in Google Maps" (`googleMapsUri`).
- Google returns at most 5 reviews per place. Do not try to get more.
- Comply with Google attribution rules: show the author attribution for each review, and don't modify review text. Show Google attribution where required by Places API terms.
- Rivers/lakes are returned as a single point, not as a shape; this is expected, just place the marker at `location`.

**Robustness**
- Handle: no network, API error (403/429/quota), empty results ("Nothing found in this area, try zooming out"), user denied location permission (the map must still work).
- Cache the last results in memory (e.g. by rounded bounds + query set) so rotating the screen or reopening the bottom sheet does not trigger a new paid request.
- Never log the API key or full request URLs containing it.

### 7. VERIFY
- Run `./gradlew clean assembleDebug` (and lint/tests if present); fix all errors and warnings related to the change.
- `grep` to confirm that no references to the old map library remain (imports, Gradle, XML, ProGuard).

### 8. SUMMARY
Give me a list of changed / deleted / added files and a short checklist of manual steps:
1. put my API key into `local.properties` (`MAPS_API_KEY=...`);
2. in Google Cloud, restrict the key to **Android apps** (package name + SHA-1 debug/release) and to **Maps SDK for Android + Places API (New)**;
3. make sure billing and a budget alert are set;
4. test on a real device.

## Rules

- Do not guess: if something is ambiguous (Compose vs XML, where to put the button, which Places SDK version works with the project's `minSdk`), ask **one concise question** before continuing.
- Do not refactor unrelated code. Do not upgrade unrelated dependencies.
- Keep API calls to the minimum: manual trigger only, minimal field mask, deduplicate and cache.
- Never print, log or commit the API key.
