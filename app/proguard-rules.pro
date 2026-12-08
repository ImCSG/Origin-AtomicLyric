-keep class com.enddream.atomiclyric.ModuleEntry { *; }
-keep class * extends io.github.libxposed.api.XposedModule { *; }
-keep class io.github.libxposed.api.** { *; }
-keep class kotlin.Metadata { *; }
-keepclassmembers class * { @kotlin.Metadata *; }
-dontwarn io.github.libxposed.api.**
-keepnames class com.enddream.atomiclyric.**

-dontwarn android.os.ServiceManager
-keep class com.hchen.superlyricapi.** { *; }
