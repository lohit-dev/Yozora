# Keep this file for application-specific R8 rules.
# AndroidX and Kotlin dependencies publish their own consumer rules.

# Injekt resolves generic types via reflection on TypeReference subclasses (genericSuperclass).
# Keep Injekt APIs and all TypeReference subclasses so R8 full mode preserves their generic Signature.
-keep class uy.kohesive.injekt.** { *; }
-keep class dev.mihon.injekt.** { *; }
-keep class * extends uy.kohesive.injekt.api.TypeReference { *; }

# Keep shared libraries exposed to dynamically loaded anime extension APKs via AnimeExtensionClassLoader.
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-keep class rx.** { *; }
-keep class org.jsoup.** { *; }
-keep class fi.iki.elonen.** { *; }
-keep class kotlinx.serialization.json.** { *; }
