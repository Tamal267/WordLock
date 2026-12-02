# kotlinx.serialization keeps its generated serializers via the library's own consumer rules.
-keepclassmembers class app.wordlock.domain.** { *** Companion; }
-keepclasseswithmembers class app.wordlock.domain.** { kotlinx.serialization.KSerializer serializer(...); }
