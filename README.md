# Medical Explorer

Android build of the LÖVE game in `app/src/embed/assets/game.love` (LÖVE 11.5).

Build: GitHub > Actions > "Build APK and Release" > Run workflow.
The signed release APK appears under Releases.

To update the game: replace `app/src/embed/assets/game.love` and push.
The LÖVE native sources (`love/src/jni`) are fetched by the workflow.
