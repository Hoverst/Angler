# Task: delete catches from the Library (Angler)

## Project context

Angler is a Ukrainian-first fishing app (`Kotlin + Compose`, applicationId `angler.fishers`, no DI).

- Catches are stored in Firestore: `users/{uid}/catches/{catchId}`.
- Photos are encoded as Base64 directly inside the document (there is no separate Storage).
- Catch management: `CatchRepository` (Firestore), `ui/catches` (camera → review → save, detail/edit), `ui/library` (`LibraryViewModel`: stats, species chips, Recent/Heaviest filters, search), `ui/home` (recent catches).
- `AuthViewModel`, `AddCatchViewModel`, `LibraryViewModel` are Activity-scoped in `MainActivity`. There is a single collector that resets state on logout.
- Branch state: `feature/logout`, all changes are uncommitted. **Do not commit anything** unless I ask.

## What needs to be done

Add the ability to **delete the user's own catches** from the Library.

### Behavior

1. In the Library the user can delete a catch:
   - primary way: a "Delete" button (trash icon) on the catch detail/edit screen;
   - additionally (if feasible, without overcomplicating): long-press on a card in the list that opens the same confirmation.
2. A confirmation dialog (Material 3 `AlertDialog`) is mandatory before deleting:
   - title: "Видалити улов?"
   - text: "Цю дію неможливо скасувати."
   - buttons: "Видалити" (accent/error color) and "Скасувати".
3. After a successful deletion:
   - navigate from the detail screen back to the Library list;
   - show a `Snackbar`: "Улов видалено";
   - the list, stats (count, heaviest, etc.), species chips and the Home screen ("recent catches") update **automatically** through the existing Firestore listeners; do not refresh them manually.
4. If a species no longer has any catches after deletion, its chip must disappear, and if it was the selected one, the filter must reset to "All".
5. If the last catch is deleted, show the existing empty state of the Library.

### Data / repository

- Add a suspend function `deleteCatch(catchId: String)` to `CatchRepository` that deletes the document `users/{currentUid}/catches/{catchId}`.
- Take the `uid` from the currently authenticated user; if there is no user, return a controlled error instead of crashing.
- Use `await()` from `kotlinx-coroutines-play-services` (if already included; otherwise use the same approach as the other repository methods).
- **Note (offline):** Firestore does not complete a write `Task` until the server is reachable. Do not block the UI waiting for it: either don't wait for server acknowledgment (the local Firestore cache will update the listeners immediately), or add a sensible timeout. Choose the approach that matches how saving/editing a catch is already done in the project, and explain your choice.
- Network/Firestore operations must run off the main thread; in `catch` blocks **always rethrow `CancellationException`**.
- The photo lives inside the document itself, so no separate file cleanup is required.

### ViewModel / UI

- Keep the deletion state (`idle / deleting / error`) in the appropriate ViewModel (`LibraryViewModel` or the detail screen's ViewModel, whichever fits the current architecture better). While in `deleting`, disable the buttons and show an indicator to prevent double taps.
- Show errors in a `Snackbar` in Ukrainian: "Не вдалося видалити улов. Спробуйте ще раз." Do not show technical messages and do not log anything unnecessary.
- All new strings go into `strings.xml` (uk), with no hardcoding in Compose.
- Follow the existing theme (`ui/theme`) and component style.
- For the button use `Icons.Outlined.Delete` (or the icon set already included; do not add new dependencies unless necessary).

### Logout

Verify that the new logic does not break the existing state reset on logout: an open dialog or detail screen must be closed, and the deletion state must be reset in the single reset place in `MainActivity`.

### Firestore rules

`firestore.rules` exists in the repository as an unpublished (untracked) file. Make sure the rules allow the owner to delete their own catches, for example:

```
match /users/{uid}/catches/{catchId} {
  allow read, create, update, delete: if request.auth != null && request.auth.uid == uid;
}
```

Do not change anything outside this rule, and remind me that the file must be published manually (Firebase Console or `firebase deploy --only firestore:rules`).

## Constraints

- Do not touch the curated map, Room, Places or their code.
- Do not add DI, new libraries or Gradle version changes.
- Do not commit changes.
- Do not print or log API keys.
- Build: JDK 21, temporarily move `gradle-daemon-jvm.properties` aside (and restore it after the build).

## Workflow

1. First read `CatchRepository`, `LibraryViewModel`, the catch detail screen and the Library screen, and briefly describe where exactly you plan to make changes.
2. Implement the changes with a minimal diff.
3. Verify the build (`assembleDebug`).
4. At the end, give the list of changed files and a short manual test plan.

## Acceptance criteria

- [ ] A catch is deleted from Firestore only after confirmation.
- [ ] The list, stats, species chips and Home update without manual refresh.
- [ ] Double-tapping does not create duplicate requests.
- [ ] An error (e.g. no `uid`) shows a clear message and the app does not crash.
- [ ] Offline mode does not freeze the UI.
- [ ] Logging out while the dialog is open does not leave a "stuck" state.
- [ ] All user-facing texts are in Ukrainian in `strings.xml`.
- [ ] The build passes and nothing is committed.
