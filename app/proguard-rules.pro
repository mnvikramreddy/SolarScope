# Add project specific ProGuard rules here.
-keep class com.solarscope.core.network.dto.** { *; }

# Moshi
-keep class com.squareup.moshi.** { *; }

# Keep generated JsonAdapter classes
-keep class **JsonAdapter { *; }