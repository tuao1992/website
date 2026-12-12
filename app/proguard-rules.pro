# Weldrite release shrinking, obfuscation and optimisation (R8 full mode).
#
# No keep rules are needed for the app's own code:
# - JSON (content.json, the Store API, Room columns) uses kotlinx.serialization's generated
#   serializers, kept by the library's bundled R8 rules; nothing is read by reflection.
# - Navigation routes are @Serializable classes resolved at compile time.
# - Room, Retrofit, OkHttp/Okio, Coil, WorkManager, DataStore and Firebase ship consumer rules.
# - Enum names written to Room and DataStore come from compile-time strings, so obfuscating
#   the enum classes cannot change stored values.

# Strip verbose and debug logging from release builds.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
