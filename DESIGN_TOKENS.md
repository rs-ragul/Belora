# 🎨 Belora Design Tokens Reference

## Color Tokens

### Light Theme
```
Primary:           #0066CC (Trust Blue)
OnPrimary:         #FFFFFF (White)
PrimaryContainer:  #E8F2FF (Light Blue)

Secondary:         #00B359 (Success Green)
OnSecondary:       #FFFFFF (White)

Tertiary:          #1976D2 (Info Blue)

Error:             #D32F2F (Red)

Surface:           #FAFAFC (Almost White)
OnSurface:         #212121 (Dark Gray)
OnSurfaceVariant:  #757575 (Medium Gray)

Outline:           #E0E0E0 (Light Gray)
OutlineVariant:    #BDBDBD (Medium Light Gray)
```

### Dark Theme
```
Primary:           #80CCFF (Light Blue)
OnPrimary:         #212121 (Dark Gray)

Secondary:         #80E6A0 (Light Green)
OnSecondary:       #212121 (Dark Gray)

Tertiary:          #80C7FF (Light Blue)

Error:             #FF8080 (Light Red)

Surface:           #121212 (Deep Black)
OnSurface:         #EEEEEE (Light Gray)
OnSurfaceVariant:  #BDBDBD (Medium Gray)

Outline:           #404040 (Dark Gray)
OutlineVariant:    #757575 (Medium Gray)
```

### Semantic Colors (Both Themes)
```
Success:           #00B359 (Green)
Warning:           #FFA500 (Orange)
Info:              #1976D2 (Blue)
Danger:            #D32F2F (Red)
```

---

## Typography Tokens

### Weights
```
Regular:           400
Medium:            500
SemiBold:          600
Bold:              700
```

### Styles

#### Display (Hero Text)
- **displayLarge**: Bold, 36sp, 44sp line height
- **displayMedium**: Bold, 28sp, 36sp line height
- **displaySmall**: SemiBold, 24sp, 32sp line height

#### Headline (Screen Titles)
- **headlineLarge**: Bold, 22sp, 28sp line height
- **headlineMedium**: SemiBold, 18sp, 24sp line height
- **headlineSmall**: SemiBold, 16sp, 22sp line height

#### Title (Card Titles)
- **titleLarge**: SemiBold, 16sp, 22sp line height, 0.15sp letter spacing
- **titleMedium**: SemiBold, 14sp, 20sp line height, 0.1sp letter spacing
- **titleSmall**: Medium, 12sp, 18sp line height, 0.1sp letter spacing

#### Body (Reading Text)
- **bodyLarge**: Normal, 16sp, 24sp line height, 0.15sp letter spacing
- **bodyMedium**: Normal, 14sp, 20sp line height, 0.25sp letter spacing
- **bodySmall**: Normal, 12sp, 16sp line height, 0.4sp letter spacing

#### Label (Buttons, Chips)
- **labelLarge**: SemiBold, 14sp, 20sp line height, 0.1sp letter spacing
- **labelMedium**: SemiBold, 12sp, 16sp line height, 0.5sp letter spacing
- **labelSmall**: Medium, 11sp, 16sp line height, 0.5sp letter spacing

---

## Spacing Tokens

```
0:      0dp
2:      2dp
4:      4dp
8:      8dp
12:     12dp
16:     16dp    (standard padding)
20:     20dp
24:     24dp    (large padding)
32:     32dp    (section spacing)
```

---

## Shape Tokens

```
ExtraSmall:     4dp   (small elements, badges)
Small:          8dp   (component parts)
Medium:         12dp  (secondary components)
Large:          16dp  (standard cards)
ExtraLarge:     20dp  (prominent cards)
Full:           28dp  (large cards, buttons)
```

---

## Elevation Tokens

```
Level 0:    No shadow
Level 1:    2dp elevation (cards, chips)
Level 2:    4dp elevation (hovered cards)
Level 3:    8dp elevation (pressed cards, sheets)
Level 4:    12dp elevation (FAB)
Level 5:    16dp elevation (dialogs)
```

### Shadow Definition
```
Ambient Color:   onSurface @ 8% opacity
Spot Color:      onSurface @ 12% opacity
```

---

## Animation Tokens

### Durations
```
Fast:       150ms   (button press, ripple)
Normal:     300ms   (screen transitions, hover)
Slow:       500ms   (important transitions)
VerySlow:   1000ms  (splash screens, intros)
```

### Easing Functions
```
Standard:           FastOutSlowIn (default movement)
Entrance:           LinearOutSlowIn (entering from off-screen)
Exit:              FastOutLinearIn (exiting to off-screen)
Emphasis:          CubicBezier (0.2, 0, 0, 1)
```

### Specific Animations
```
ButtonPress:       Scale to 96% @ 150ms
CardHover:         Elevation 2→8dp @ 200ms
FadeInScreen:      Opacity 0→1 @ 300ms
SlideInUp:         Translate +30dp→0 @ 300ms
Shimmer:           Opacity cycle @ 1500ms loop
PullRefresh:       Rotation animation
```

---

## Touch Target Sizes

```
Minimum:        48dp × 48dp (WCAG AA accessibility)
Button:         56dp height × fillMaxWidth
Icon Button:    48dp × 48dp
Chip:           32dp height × auto width
TextField:      56dp height × fillMaxWidth
Card:           flexible (min 200dp width)
```

---

## Padding & Margins

### Screen Level
```
Horizontal:     24dp
Vertical:       16dp (top), 24dp (bottom)
SafeArea:       Handle system insets
```

### Component Level
```
Button:         14dp vertical, 24dp horizontal
Card:           16dp
TextField:      16dp
Chip:           8dp vertical, 12dp horizontal
List Item:      16dp horizontal, 12dp vertical
```

### Spacing Between Elements
```
Small gap:      8dp
Normal gap:     12dp
Large gap:      16dp
Section break:  32dp
```

---

## Breakpoints (Responsive)

```
Compact:        < 600dp (phones)
Medium:         600-839dp (tablets, landscape)
Expanded:       ≥ 840dp (large tablets, desktops)
```

---

## Opacity Levels

```
Disabled:       38% (disabled state)
Hover:          8% (subtle background)
Focus:          12% (focus indicator)
Pressed:        12% (pressed state)
Drag:           16% (dragging state)
DragAlpha:      48% (very faded)
```

---

## Font Family

```
Default:        System Sans-Serif (Roboto on Android)
Display:        Same (no custom fonts)
Fallback:       Serif (system default)
```

---

## Accessibility Levels

### Contrast Ratios (WCAG)
```
Normal Text:         4.5:1 (AA minimum)
Large Text:          3:1 (AA minimum)
UI Components:       3:1 (AA minimum)
Belora Target:       7:1 (AAA for premium feel)
```

### Touch Targets
```
Minimum:        48dp × 48dp
Recommended:    56dp × 56dp
Buttons:        48-56dp height
Spacing:        8dp minimum between targets
```

---

## Component Specifications

### Button
```
Height:         56dp
Padding:        14dp vertical, 24dp horizontal
Shape:          RoundedCornerShape(12.dp)
Elevation:      0dp (normal), 8dp (pressed)
```

### TextField
```
Height:         56dp
Shape:          RoundedCornerShape(12.dp)
Border:         1.5dp outline
Padding:        16dp (internal)
```

### Card
```
Min Height:     auto
Shape:          RoundedCornerShape(16.dp)
Elevation:      2dp (normal), 8dp (hover)
Padding:        16dp
```

### Chip
```
Height:         32dp
Shape:          RoundedCornerShape(20.dp)
Padding:        12dp horizontal
```

### FAB
```
Size:           56dp
Shape:          RoundedCornerShape(16.dp)
Elevation:      16dp
Icon Size:      24dp
```

---

## State Colors

### Enabled
```
Background:     Primary/Secondary
Content:        On Primary/Secondary
Border:         Outline
```

### Disabled
```
Background:     Outline @ 50%
Content:        OnSurface @ 50%
Border:         Outline @ 30%
```

### Error
```
Background:     Error
Content:        OnError
Border:         Error
```

### Hover/Pressed
```
Elevation:      Increase
Opacity:        98-100%
Scale:          96-100%
```

---

## Dark Mode Guidelines

1. **Never pure black** - Use #121212 (very dark gray)
2. **Never pure white** - Use #EEEEEE (very light gray)
3. **Higher brightness** for dark theme colors
4. **Same saturation** for both themes
5. **Test on dark backgrounds** - ensure readability
6. **Allow user override** - manual dark mode toggle

---

## Usage Examples

### Text
```kotlin
Text(
    text = "Hello",
    style = MaterialTheme.typography.bodyLarge,
    color = MaterialTheme.colorScheme.onSurface
)
```

### Button
```kotlin
BelloraPrimaryButton(
    label = "Click",
    onClick = { },
    modifier = Modifier
        .height(56.dp)
        .fillMaxWidth()
)
```

### Card
```kotlin
BelloraCard(
    cornerRadius = 16,
    elevation = 2
) {
    Text("Card content")
}
```

### Shape
```kotlin
modifier = Modifier
    .clip(RoundedCornerShape(16.dp))
    .background(MaterialTheme.colorScheme.surface)
```

### Shadow
```kotlin
modifier = Modifier
    .shadow(
        elevation = 8.dp,
        shape = RoundedCornerShape(16.dp),
        ambientColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
        spotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    )
```

---

**Last Updated**: January 5, 2026  
**Status**: Complete Design Token System
