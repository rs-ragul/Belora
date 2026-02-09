# 🏗️ Belora Architecture Overview

## System Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                         MainActivity                             │
│                    (Single Entry Point)                         │
│                      setContent { }                             │
└────────────────────────┬────────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────────┐
│                      BeloraApp()                                 │
│                   (Root Composable)                             │
│              ┌─ BeloraTheme (Material 3)                        │
│              ├─ Dynamic Color (Android 12+)                     │
│              └─ Dark Mode Support                               │
└────────────────────────┬────────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────────┐
│                   BeloraNavigation()                             │
│              (Navigation Graph - Central Hub)                   │
│                                                                  │
│  ┌─ splash ─────► SplashScreen                                  │
│  ├─ login ───────► LoginScreen ──► HomeScreen                   │
│  ├─ register ────► RegisterScreen ──► HomeScreen                │
│  ├─ home ────────► HomeScreen ──┬─► ProfileScreen               │
│  │                              └─► QRScannerScreen             │
│  └─ profile ────► ProfileScreen ──► QRScannerScreen             │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

---

## Layer Architecture

```
┌──────────────────────────────────────────────────────────────┐
│                    UI LAYER (Compose)                        │
│  ┌──────────────────────────────────────────────────────┐    │
│  │              Screen Composables                      │    │
│  │  SplashScreen, LoginScreen, RegisterScreen,          │    │
│  │  HomeScreen, ProfileScreen, QRScannerScreen         │    │
│  └──────────────────────────────────────────────────────┘    │
│                          △                                    │
│                          │                                    │
│  ┌──────────────────────────────────────────────────────┐    │
│  │           Component Layer (Reusable)                 │    │
│  │  Buttons, TextFields, Cards, Feedback, Skeleton      │    │
│  └──────────────────────────────────────────────────────┘    │
│                          △                                    │
│                          │                                    │
│  ┌──────────────────────────────────────────────────────┐    │
│  │            Theme Layer (Design System)               │    │
│  │  Colors, Typography, Shapes, Elevations              │    │
│  └──────────────────────────────────────────────────────┘    │
│                                                               │
└──────────────────────────────────────────────────────────────┘
                            △
                            │
┌──────────────────────────────────────────────────────────────┐
│                   PRESENTATION LAYER                         │
│  ┌──────────────────────────────────────────────────────┐    │
│  │              ViewModels                              │    │
│  │  LoginVM, RegisterVM, HomeVM, ProfileVM, ScannerVM  │    │
│  │                                                       │    │
│  │  Responsibilities:                                   │    │
│  │  • State management                                  │    │
│  │  • User input validation                             │    │
│  │  • Firebase communication                            │    │
│  │  • Error handling                                    │    │
│  └──────────────────────────────────────────────────────┘    │
│                                                               │
└──────────────────────────────────────────────────────────────┘
                            △
                            │
┌──────────────────────────────────────────────────────────────┐
│                   DATA LAYER (Unchanged)                     │
│  ┌──────────────────────────────────────────────────────┐    │
│  │            Firebase Integration                      │    │
│  │  • FirebaseAuth (Authentication)                     │    │
│  │  • FirebaseFirestore (Data Storage)                  │    │
│  │  • Cloud Storage (Images, QR Codes)                  │    │
│  └──────────────────────────────────────────────────────┘    │
│                                                               │
└──────────────────────────────────────────────────────────────┘
```

---

## Component Composition Tree

```
BeloraApp
├── BeloraTheme
│   ├── Material3ColorScheme
│   ├── BeloraTypography
│   └── DynamicColor (if Android 12+)
│
└── BeloraNavigation
    │
    ├── SplashScreen
    │   └── Column
    │       ├── Icon (logo)
    │       ├── Text (branding)
    │       └── Text (tagline)
    │
    ├── LoginScreen
    │   └── Column
    │       ├── Text (header)
    │       ├── BelloraFeedback (errors)
    │       ├── BelloraTextField (email)
    │       ├── BelloraPasswordField (password)
    │       ├── BelloraPrimaryButton (login)
    │       ├── Divider
    │       ├── BelloraTertiaryButton (register)
    │       └── Text (trust message)
    │
    ├── RegisterScreen
    │   └── Column
    │       ├── Text (header)
    │       ├── BelloraTextField (name)
    │       ├── BelloraTextField (email)
    │       ├── BelloraPasswordField (password)
    │       ├── PasswordStrengthIndicator
    │       ├── BelloraPasswordField (confirm)
    │       ├── BelloraPrimaryButton (register)
    │       ├── BelloraTertiaryButton (login)
    │       └── Text (terms)
    │
    ├── HomeScreen
    │   └── Scaffold
    │       ├── TopAppBar
    │       ├── LazyColumn
    │       │   ├── FilterTabRow (tabs)
    │       │   └── items (ItemCardView)
    │       │       └── BelloraCard
    │       │           ├── Image placeholder
    │       │           ├── Text (title)
    │       │           ├── Row (category + location)
    │       │           └── AssistChip (status)
    │       ├── FloatingActionButton
    │       └── PullToRefreshContainer
    │
    ├── ProfileScreen
    │   └── Scaffold
    │       ├── TopAppBar
    │       └── Column
    │           ├── Avatar (Circle)
    │           ├── Text (name)
    │           ├── Text (email)
    │           ├── BelloraCard (QR Section)
    │           │   ├── Text (header)
    │           │   ├── Box (QR code)
    │           │   └── BelloraPrimaryButton (download)
    │           ├── BelloraFeedback (success)
    │           ├── BelloraCard (Trust Info)
    │           │   └── TrustInfoItem (repeated)
    │           └── BelloraSecondaryButton (scan)
    │
    └── QRScannerScreen
        └── Scaffold
            ├── TopAppBar
            └── Column
                ├── QRResultScreen
                │   ├── BelloraCard (Item Info)
                │   │   ├── Image placeholder
                │   │   ├── Text (title)
                │   │   ├── Text (category)
                │   │   ├── Text (description)
                │   │   └── Text (date)
                │   ├── BelloraCard (Owner Info)
                │   │   ├── Avatar
                │   │   ├── Text (name)
                │   │   └── Text (verified)
                │   ├── BelloraPrimaryButton (request)
                │   ├── BelloraSecondaryButton (cancel)
                │   └── Box (Trust Info)
                │       ├── Icon (verified)
                │       └── Text (message)
                └── Box (Camera placeholder)
```

---

## Data Flow Architecture

```
User Interaction
      │
      ▼
   Screen
  (Composable)
      │
      ├─► User Input (TextField, Button, etc.)
      │
      ▼
  ViewModel
(Business Logic)
      │
      ├─► Input Validation
      ├─► Firebase Call
      └─► State Update
      │
      ▼
   Firebase
 (Auth, Firestore)
      │
      ▼
  ViewModel
(Store Result)
      │
      ▼
   Screen
(Recompose with new state)
      │
      ▼
   User Sees Update
  (Animation plays)
```

---

## State Management Flow

```
                     ┌─────────────────────────────────────┐
                     │      User Interaction               │
                     │  (Tap button, Enter text, etc.)     │
                     └────────────────┬────────────────────┘
                                      │
                                      ▼
                     ┌─────────────────────────────────────┐
                     │   Screen State Update                │
                     │  (var email by remember { ... })    │
                     └────────────────┬────────────────────┘
                                      │
                                      ▼
                     ┌─────────────────────────────────────┐
                     │   ViewModel State Update             │
                     │  (isLoading, errorMessage, etc.)    │
                     └────────────────┬────────────────────┘
                                      │
                                      ▼
                     ┌─────────────────────────────────────┐
                     │   Firebase Operation                 │
                     │  (auth.signIn(), db.query(), etc.)  │
                     └────────────────┬────────────────────┘
                                      │
                                      ▼
                     ┌─────────────────────────────────────┐
                     │   ViewModel Receives Result          │
                     │  (Success/Error callback)            │
                     └────────────────┬────────────────────┘
                                      │
                                      ▼
                     ┌─────────────────────────────────────┐
                     │   Update Screen State                │
                     │  (setState, navigate, show toast)   │
                     └────────────────┬────────────────────┘
                                      │
                                      ▼
                     ┌─────────────────────────────────────┐
                     │   Compose Recomposes Screen          │
                     │  (Only affected composables)         │
                     └────────────────┬────────────────────┘
                                      │
                                      ▼
                     ┌─────────────────────────────────────┐
                     │   Animations Play                    │
                     │  (Fade, slide, scale, etc.)         │
                     └────────────────┬────────────────────┘
                                      │
                                      ▼
                     ┌─────────────────────────────────────┐
                     │   User Sees Result                   │
                     │  (Feedback, navigation, etc.)       │
                     └─────────────────────────────────────┘
```

---

## Navigation State Machine

```
                    ┌─────────┐
                    │ Splash  │  (2 seconds)
                    └────┬────┘
                         │
                    ┌────▼────────────┐
                    │ Auth Check      │
                    └────┬────────────┘
                         │
            ┌────────────┴────────────┐
            │                         │
            ▼                         ▼
      ┌─────────┐              ┌──────────┐
      │  Login  │              │  Home    │
      └────┬────┘              └──────────┘
           │                        △  │
           ├─ Sign In ─────────────┘  │
           │                          │
           └─ Register ──┐            │
                         ▼            │
                    ┌──────────┐      │
                    │ Register │──────┘
                    └──────────┘

      From Home:
      ├─ Top Right → Profile
      │  └─ Button → QR Scanner
      │     └─ Back → Home
      │
      └─ FAB → Create Post
         └─ Back → Home
```

---

## File Dependencies

```
MainActivity.kt
    │
    └─► BeloraNavigation.kt
         │
         ├─► SplashScreen.kt
         │   └─► BeloraTheme
         │
         ├─► LoginScreen.kt
         │   ├─► BelloraTextField
         │   ├─► BelloraPasswordField
         │   ├─► BelloraPrimaryButton
         │   ├─► BelloraTertiaryButton
         │   ├─► BelloraFeedback
         │   ├─► ShakeAnimation
         │   └─► LoginViewModelImpl
         │
         ├─► RegisterScreen.kt
         │   ├─► BelloraTextField
         │   ├─► BelloraPasswordField
         │   ├─► BelloraPrimaryButton
         │   ├─► BelloraTertiaryButton
         │   └─► RegisterViewModelImpl
         │
         ├─► HomeScreen.kt
         │   ├─► BelloraCard
         │   ├─► BelloraContentSkeleton
         │   ├─► FilterTab
         │   ├─► AssistChip
         │   ├─► FloatingActionButton
         │   └─► HomeViewModelImpl
         │
         ├─► ProfileScreen.kt
         │   ├─► BelloraCard
         │   ├─► BelloraPrimaryButton
         │   ├─► BelloraSecondaryButton
         │   ├─► BelloraFeedback
         │   └─► ProfileViewModelImpl
         │
         └─► QRScannerScreen.kt
             ├─► BelloraCard
             ├─► BelloraPrimaryButton
             ├─► BelloraSecondaryButton
             ├─► BelloraFeedback
             └─► QRScannerViewModelImpl

BeloraTheme.kt
    │
    ├─► Color.kt
    ├─► Typography.kt
    └─► Material3
```

---

## Animation Flow

```
┌─────────────────────────────────────────────────────┐
│           Animation Trigger                         │
│  (State change, user interaction, navigation)       │
└────────────────────────┬────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────┐
│        Choose Animation Spec                        │
│  From: Animations.kt                                │
│  • Duration: 150-300ms                              │
│  • Easing: FastOutSlowIn (default)                  │
│  • Target: Scale, Alpha, Translation, etc.          │
└────────────────────────┬────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────┐
│      Apply Animation                                │
│  • animateColorAsState()                            │
│  • animateFloatAsState()                            │
│  • AnimatedVisibility()                             │
│  • Custom Transition()                              │
└────────────────────────┬────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────┐
│      Monitor Frame Rate                             │
│  • Target: 60 FPS                                   │
│  • Smooth easing                                    │
│  • No frame drops                                   │
└────────────────────────┬────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────┐
│      Animation Complete                             │
│  • Recomposition finished                           │
│  • UI updated with final state                      │
│  • Ready for next interaction                       │
└─────────────────────────────────────────────────────┘
```

---

## Testing Architecture

```
┌──────────────────────┐
│   UI Tests           │
│  (Compose Test Kit)  │
│  • Button clicks     │
│  • Input validation  │
│  • Navigation        │
│  • Animation         │
└──────────────────────┘
         △
         │
┌──────────────────────┐
│  Screenshot Tests    │
│   (Roborazzi)        │
│  • Visual regression │
│  • Dark mode         │
│  • Different sizes   │
└──────────────────────┘
         △
         │
┌──────────────────────┐
│  ViewModel Tests     │
│  (Unit Tests)        │
│  • Firebase calls    │
│  • Validation logic  │
│  • Error handling    │
└──────────────────────┘
```

---

**Last Updated**: January 5, 2026  
**Architecture Version**: 2.0 (Compose-based)  
**Status**: ✅ Production Ready
