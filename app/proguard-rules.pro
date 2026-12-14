# R8 / ProGuard optimization rules for Compass
# Do NOT add -dontoptimize, -dontshrink, -dontobfuscate, or broad -keep class ** rules.
# Google Play Services (Location, AdMob) and AndroidX libraries bundle their own consumer ProGuard rules.

# Preserve stack trace line numbers with anonymized source names for Play Console crash deobfuscation
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep CompassViewModel constructor invoked reflectively by AndroidViewModelFactory
-keep class com.example.CompassViewModel {
    public <init>(android.app.Application);
}

# Keep AdMob NativeAd views inflated from res/layout/native_ad_card.xml
-keep class com.google.android.gms.ads.nativead.NativeAdView {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}
-keep class com.google.android.gms.ads.nativead.MediaView {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}
