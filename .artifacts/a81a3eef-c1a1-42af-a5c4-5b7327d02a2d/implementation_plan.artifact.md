# Support for Limited Gallery Access (Android 14+)

The app currently shows a "Permesso negato" (Permission denied) Toast when the user selects "Select photos and videos" on Android 14+. This is because the app only checks for full `READ_MEDIA_IMAGES` access and doesn't account for the partial access granted via `READ_MEDIA_VISUAL_USER_SELECTED`.

## Proposed Changes

### [Component Name]

#### [MODIFY] [InsertActivity.java](file:///C:/Dev/AI-Photos/app/src/main/java/com/andrea/aiphotos/InsertActivity.java)

- Change `permissionLauncher` to use `ActivityResultContracts.RequestMultiplePermissions()`.
- Update the callback logic to allow proceeding if *either* full or partial access is granted.
- Update `checkPermission()` to request the correct set of permissions based on the Android version (API 34+ vs API 33 vs older).

## Verification Plan

### Manual Verification
- **Android 14+ (API 34+):**
    - Choose "Select photos and videos", pick a photo, and verify the app proceeds to its own gallery picker without error.
    - Choose "Allow all" and verify full access works.
- **Android 13 (API 33):**
    - Verify `READ_MEDIA_IMAGES` works as expected.
- **Android 12 and below:**
    - Verify `READ_EXTERNAL_STORAGE` works as expected.
