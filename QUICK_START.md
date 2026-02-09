# 🚀 Belora Quick Start Guide - UI/UX Upgrade

## What Changed?

Your Belora app has been **completely redesigned** with:
- ✨ Jetpack Compose (modern UI framework)
- 🎨 Material 3 Design System (premium aesthetic)
- 🎬 Smooth animations (60fps)
- 🌈 Dynamic Color support (Android 12+)
- ♿ Full accessibility (WCAG AA)

---

## 👨‍💻 For Developers

### Quick Integration Checklist

- [ ] Read `COMPOSE_IMPLEMENTATION_GUIDE.md` (architecture overview)
- [ ] Read `UI_UPGRADE_SUMMARY.md` (what was built)
- [ ] Review `ui/theme/Theme.kt` (color system)
- [ ] Review `ui/components/` (reusable components)
- [ ] Update `viewmodels/` with real Firebase logic
- [ ] Test on Android 12+ device (Dynamic Color)
- [ ] Test dark mode (`Settings > Display > Dark Theme`)

### Common Tasks

#### Add a New Button
```kotlin
BelloraPrimaryButton(
    label = "Click Me",
    onClick = { /* action */ },
    modifier = Modifier.fillMaxWidth()
)
```

#### Add a New TextField
```kotlin
BelloraTextField(
    value = state,
    onValueChange = { state = it },
    label = "Enter text",
    isError = false
)
```

#### Show Feedback Message
```kotlin
BelloraFeedback(
    message = "Success!",
    type = FeedbackType.Success,
    visible = showSuccess
)
```

#### Add a Card
```kotlin
BelloraCard(
    onClick = { /* action */ },
    cornerRadius = 16
) {
    Text("Card content")
}
```

#### Navigate Between Screens
```kotlin
// In BeloraNavigation.kt, routes are already set up
// Just call the navigation lambdas passed to screens
onNavigateToProfile()  // Pre-wired in composables
onNavigateToHome()
```

---

## 🔧 Setup Steps

### 1. Build the Project
```bash
./gradlew build
```

### 2. Run on Device/Emulator
```bash
./gradlew installDebug
```

### 3. Check Compose Rendering
- Open device Developer Options
- Enable "Show layout bounds"
- Verify no janky animations (should be 60fps)

### 4. Test Dark Mode
- Settings > Display > Dark Theme
- Verify colors adapt correctly

### 5. Test Dynamic Color (Android 12+)
- Change wallpaper
- Watch app colors adapt automatically

---

## 📱 What Each Screen Does

### Splash Screen
- Shows Belora branding for 2 seconds
- Auto-navigates to login if logged out
- Auto-navigates to home if logged in

### Login Screen
- Email & password input with validation
- Shows error messages with animations
- "Create Account" link for new users
- Trust message at bottom

### Register Screen
- Full name, email, password inputs
- Real-time password strength indicator
- Clear validation feedback
- Sign-in link for existing users

### Home Screen
- Pull down to refresh items
- Swipe filter tabs (All/Lost/Found)
- Tap + to create new post
- Tap card to view item details
- Top-right icons: QR scanner, profile

### Profile Screen
- User info (name, email, join date)
- Large QR code (scan-able)
- Download QR button with success animation
- Why Belora is trustworthy section

### QR Scanner Screen
- Camera view (placeholder)
- Scan QR to see item details
- "Request Item" button to contact owner
- Trust verification badge

---

## 🎨 Customizing Colors

Edit `ui/theme/Color.kt`:

```kotlin
val BeloraPrimary = Color(0xFF0066CC)  // Change this to your brand color
val BelloraSecondary = Color(0xFF00B359)  // Secondary accent
```

The app will automatically generate light/dark variants.

---

## 📝 Common Errors & Fixes

### "Cannot find symbol: @Composable"
Make sure you have:
```kotlin
import androidx.compose.runtime.Composable
```

### Preview not showing
Add this to your composable:
```kotlin
@Preview
@Composable
fun MyScreenPreview() {
    BeloraTheme {
        MyScreen()
    }
}
```

### Animations too fast/slow
Change `tween(millis)` in `ui/animations/Animations.kt`:
```kotlin
tween(300)  // 300 milliseconds
```

### Colors not changing
Make sure you're using `MaterialTheme.colorScheme.primary` not hardcoded colors.

---

## 🧪 Testing

### UI Tests
```bash
./gradlew connectedAndroidTest
```

### Screenshot Tests
```bash
./gradlew screenshotTest
```

### Dark Mode Testing
```kotlin
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun MyScreenDarkPreview() {
    BeloraTheme {
        MyScreen()
    }
}
```

---

## 📚 Next Steps

1. **Connect to Firebase**
   - Implement login/register logic in ViewModels
   - Load items from Firestore in HomeScreen
   - Implement QR code generation

2. **Add Image Support**
   - Integrate Coil or Glide for image loading
   - Show item images in cards
   - Allow users to upload item photos

3. **Implement Camera**
   - Use CameraX for QR scanning
   - Integrate ML Kit for QR detection
   - Handle camera permissions

4. **Add Chat**
   - Create chat screen
   - Implement real-time messaging
   - Show notification badge

5. **Publish to Play Store**
   - Build release APK
   - Create app listing
   - Submit for review

---

## 💡 Pro Tips

1. **Use `remember`** for local state:
```kotlin
var email by remember { mutableStateOf("") }
```

2. **Use `LazyColumn`** for lists, not `Column`:
```kotlin
LazyColumn {
    items(items) { item ->
        ItemView(item)
    }
}
```

3. **Extract composables** to avoid recomposition:
```kotlin
// GOOD: Separate composable
@Composable
fun UserCard(user: User) { ... }

// BAD: Nested lambda
items(users) { user ->
    // Don't define UI here
}
```

4. **Always use `Modifier.fillMaxWidth()`** for full-width elements

5. **Test preview performance**:
```bash
./gradlew previewDebugRender
```

---

## 🎯 Success Metrics

When complete, users should say:

> "This app feels premium and professional"
> "The design is clean and easy to use"
> "Interactions are smooth and responsive"
> "It feels trustworthy and secure"

---

## 🆘 Need Help?

### Documentation
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [Material Design 3](https://m3.material.io)
- [Android Dev](https://developer.android.com)

### In This Project
- `COMPOSE_IMPLEMENTATION_GUIDE.md` - Full architecture
- `UI_UPGRADE_SUMMARY.md` - What was built
- `ui/theme/` - Color & typography
- `ui/components/` - Reusable components

---

## 📞 Questions?

Check the source code comments - they explain:
- Why each animation exists
- How to use each component
- Best practices for Compose

---

**Version**: Belora 2.0 (Compose)  
**Last Updated**: January 5, 2026  
**Status**: ✅ Ready for Firebase Integration
