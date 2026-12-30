# Keep InputMethodService and companion activity entry points
-keep public class com.airkeys.keyboard.service.AirKeysImeService { *; }
-keep public class com.airkeys.keyboard.MainActivity { *; }
-keep public class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}
