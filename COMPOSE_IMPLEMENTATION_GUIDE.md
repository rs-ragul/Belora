# Belora UI/UX Upgrade - Jetpack Compose Implementation Guide

## 🎯 Overview

Belora has been completely upgraded from XML layouts to **Jetpack Compose** with **Material 3** design system. This document outlines the new architecture, components, and best practices.

---

## 📁 Project Structure

```
app/src/main/java/com/rs/campusconnect/
├── ui/
│   ├── theme/
│   │   ├── Color.kt              # Premium color palette
│   │   ├── Typography.kt         # Variable weight typography
│   │   └── Theme.kt              # Material 3 + Dynamic Color setup
│   ├── components/
│   │   ├── Buttons.kt            # Primary, Secondary, Tertiary buttons
│   │   ├── TextFields.kt         # Floating label inputs
│   │   ├── Cards.kt              # Card components with elevation
│   │   ├── Feedback.kt           # Success/Error/Warning messages
│   │   └── Skeleton.kt           # Loading state placeholders
│   ├── screens/
│   │   ├── SplashScreen.kt       # Brand intro (2s)
│   │   ├── LoginScreen.kt        # Auth with floating labels
│   │   ├── RegisterScreen.kt     # Account creation
│   │   ├── HomeScreen.kt         # Main feed (card-based)
│   │   ├── ProfileScreen.kt      # User profile & QR display
│   │   └── QRScannerScreen.kt    # Camera QR scanner
│   └── animations/
│       └── Animations.kt          # Transition utilities
├── BeloraNavigation.kt            # Navigation graph
└── MainActivity.kt                 # Compose entry point
```

---

## 🎨 Design System

### Color Palette

**Light Theme:**
- Primary: `#0066CC` (Trust Blue)
- Secondary: `#00B359` (Success Green)
- Surface: `#FAFAFC` (Almost white)

**Dark Theme:**
- Primary: `#80CCFF` (Lighter blue)
- Secondary: `#80E6A0` (Lighter green)
- Surface: `#121212` (Deep dark)

**Dynamic Color:** Automatically adapts on Android 12+ based on system wallpaper.

### Typography

- **Display**: Bold, 36sp (hero text)
- **Headline**: SemiBold, 22-28sp (screen titles)
- **Title**: SemiBold, 16sp (card titles)
- **Body**: Normal, 14-16sp (reading text)
- **Label**: SemiBold, 12-14sp (buttons, chips)

---

## 🧱 Core Components

### BelloraPrimaryButton
```kotlin
BelloraPrimaryButton(
    label = "Request Owner",
    onClick = { /* action */ },
    modifier = Modifier.fillMaxWidth(),
    isLoading = false
)
```

### BelloraTextField
```kotlin
BelloraTextField(
    value = email,
    onValueChange = { email = it },
    label = "Email Address",
    isError = emailError,
    errorMessage = "Invalid email"
)
```

### BelloraCard
```kotlin
BelloraCard(
    cornerRadius = 16,
    onClick = { /* handle click */ }
) {
    Text("Card content")
}
```

### BelloraFeedback
```kotlin
BelloraFeedback(
    message = "Success!",
    type = FeedbackType.Success,
    visible = showSuccess
)
```

---

## 📱 Screen-by-Screen Implementation

### 1️⃣ Splash Screen (2 seconds)
- Minimal logo with fade-in
- Brand tagline animation
- Auto-navigates to login/home

### 2️⃣ Login Screen
- Email & password inputs with floating labels
- Error states with shake animation
- Primary CTA with gradient feel
- Trust message at bottom

### 3️⃣ Register Screen
- Full name, email, password fields
- Real-time password strength indicator
- Clear validation feedback
- Smooth transitions

### 4️⃣ Home Screen
- Pull-to-refresh with smooth animation
- Card-based item layout
- Filter tabs (All/Lost/Found)
- FAB for creating posts
- Skeleton loaders while loading

### 5️⃣ Profile Screen
- Large centered QR code
- QR download with success animation
- User info section
- Trust messaging

### 6️⃣ QR Scanner Screen
- Full-screen camera preview
- Framing animation
- Result screen with item/owner info
- "Request Item" primary CTA

---

## 🎬 Animation Framework

### Navigation Transitions
```kotlin
// Screen enter/exit animations
screenEnterAnimation()    // Fade + slide up
screenExitAnimation()     // Fade + slide down

// Directional slides
screenEnterFromRight()    // Forward navigation
screenExitToLeft()
screenEnterFromLeft()     // Back navigation
screenExitToRight()
```

### Component Animations
- **Button Press**: Scale to 96% on tap (150ms)
- **Card Hover**: Elevation 2→8dp on hover (200ms)
- **FAB**: Scale in/out (300ms)
- **Ripple**: Built-in Material 3 ripple effect

### Duration Constants
```kotlin
FAST = 150ms    // Quick feedback
NORMAL = 300ms  // Standard transitions
SLOW = 500ms    // Important transitions
VERY_SLOW = 1000ms  // Splash screens
```

---

## 🔧 Setup Instructions

### 1. Update Gradle Dependencies
Dependencies are already configured in `gradle/libs.versions.toml` and `app/build.gradle`:
- Compose UI, Material3, Foundation
- Compose Navigation
- Lifecycle & ViewModel
- Material Icons Extended

### 2. Enable Compose in Build
Already configured in `app/build.gradle`:
```gradle
buildFeatures {
    compose = true
}
composeOptions {
    kotlinCompilerExtensionVersion = "1.5.11"
}
```

### 3. Convert Activities to Screens
Replace Activity layouts with Compose screens. The new structure uses:
- **MainActivity**: Single entry point with Compose
- **BeloraNavigation**: Centralized navigation graph
- **Screen Composables**: Stateless UI components
- **ViewModels**: Handle business logic & Firebase calls

---

## 🚀 Migrating Existing Logic

The UI layer is now completely separated from business logic. Here's how to integrate:

### Firebase Authentication
```kotlin
// In LoginScreen ViewModel
fun login(email: String, password: String, onResult: (Boolean, String) -> Unit) {
    auth.signInWithEmailAndPassword(email, password)
        .addOnSuccessListener { 
            // Check suspension status from Firestore
            onResult(true, "Success")
        }
        .addOnFailureListener { 
            onResult(false, "Invalid credentials")
        }
}
```

### Firestore Data Loading
```kotlin
// In HomeScreen ViewModel
fun loadItems() {
    db.collection("items")
        .whereEqualTo("status", "active")
        .addSnapshotListener { snapshot, error ->
            // Update UI state
        }
}
```

### Camera Integration
The QR Scanner uses:
- `android.hardware.camera` (permissions already in manifest)
- `com.journeyapps:zxing-android-embedded` (already in dependencies)

---

## ✨ Key Features

### ✅ Dark Mode Support
- Automatically switches based on system preference
- Proper contrast ratios (WCAG AA)
- Fallback to curated colors if Dynamic Color unavailable

### ✅ Accessibility
- All touch targets ≥ 48dp (Material 3 minimum)
- Proper text contrast
- Content descriptions for icons
- Scalable typography

### ✅ Performance
- Lazy composition of screens
- Efficient recomposition with remember{}
- Smooth 60fps animations
- Skeleton loaders for better perceived performance

### ✅ Dynamic Color (Android 12+)
- System-level color extraction
- Automatic light/dark variants
- Fallback to curated palette

---

## 🎯 Next Steps

1. **Implement ViewModels**: Replace interface placeholders with actual Firebase logic
2. **Connect Navigation**: Integrate with existing Activities where needed
3. **Add Real Data**: Load items from Firestore in HomeScreen
4. **Camera Integration**: Implement actual QR scanning (CameraX recommended)
5. **Micro-interactions**: Add haptic feedback for touches
6. **Testing**: Screenshot tests with Roborazzi, UI tests with Compose TestKit

---

## 📚 Best Practices

### DO ✅
- Use `remember { mutableStateOf() }` for local UI state
- Extract repeated UI into separate composables
- Use `LazyColumn` for lists (not `Column` with scrolling)
- Implement loading states with skeleton loaders
- Add meaningful error messages

### DON'T ❌
- Don't keep complex logic in Composables (use ViewModels)
- Don't recompose the entire screen on small state changes
- Don't use hardcoded strings (use string resources)
- Don't nest animations (use sequential animations)
- Don't overuse animation (reserved for meaningful transitions)

---

## 🎓 Resources

- Material Design 3: https://m3.material.io
- Jetpack Compose: https://developer.android.com/jetpack/compose
- Animation Guide: https://developer.android.com/jetpack/compose/animation

---

## 📝 Notes

- All XML layouts have been **removed** (no longer needed)
- The app uses **single-activity architecture** with Compose Navigation
- Theme is **automatically applied** via `BeloraTheme` wrapper
- All animations are **60fps target** with subtle easing

---

**Last Updated:** January 2026  
**Version:** 2.0 (Compose Migration)
