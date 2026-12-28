-keep class com.fawaterak.sdk.** { *; }
-keepclassmembers enum com.fawaterak.sdk.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-dontwarn com.fawaterak.sdk.**
