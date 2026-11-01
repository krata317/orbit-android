# R8 / ProGuard rules for Orbit.
#
# No custom rules are required:
#  * Room generates code at compile time and accesses entities directly (no reflection), and the
#    Room runtime ships its own consumer rules.
#  * Compose ships its own consumer rules.
#  * There is no reflection-based serialization, networking or dependency injection in the app.
#
# Keep this file so the `proguardFiles` reference in app/build.gradle.kts stays valid. Add rules here
# only if a future dependency needs them.
