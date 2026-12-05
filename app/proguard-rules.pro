# TDLib вызывается из нативного кода по именам классов
-keep class org.drinkless.td.libcore.telegram.** { *; }
-keep class org.drinkless.tdlib.** { *; }
-keepclassmembers class * { native <methods>; }
