# UI Redesign Documentation

## Overview
This document describes the UI redesign changes implemented for the Road Guide application, focusing on the main tracker screen and navigation.

---

## Main Changes

### 1. Tracker Screen Redesign

#### Before
- Header with time and menu icon at the top
- Multiple duplicate navigation buttons
- Quick Actions block in the main view
- Unformatted "Unavailable" values causing layout issues
- No Bottom Sheet mechanism

#### After
- **Full-screen map** (100% height by default)
- **Bottom Sheet** with pull-to-reveal mechanism
- **Compact controls** (40x40px) in the top-right corner
- **Formatted empty values** ("—" instead of "Unavailable")
- **Simplified navigation** (removed duplicates)

---

## Bottom Sheet Implementation

### Structure
```
┌─────────────────────────────────────────┐
│              MAP (dynamic height)         │
│         [Controls: + - 🔍 🎯]           │
├─────────────────────────────────────────┤
│  ┌───────────────────────────────────┐   │
│  │       Handle Bar + "Pull up"       │   │ ← Hidden state (only handle visible)
│  └───────────────────────────────────┘   │
├─────────────────────────────────────────┤
│  ┌───────────────────────────────────┐   │
│  │  ✅ Tracking Enabled    [⚙️]      │   │
│  │                                       │   │
│  │  ┌──────┐ ┌──────┐ ┌──────┐      │   │
│  │  │12.4km│ │3h25m│ │Walk  │      │   │ ← Partially Expanded (~40% height)
│  │  └──────┘ └──────┘ └──────┘      │   │
│  │                                       │   │
│  │  ┌─────┐ ┌─────┐ ┌─────┐ ┌─────┐ │   │
│  │  │🌡22°C│ │💨8km│ │☁50%│ │🌫12µg│ │   │
│  │  └─────┘ └─────┘ └─────┘ └─────┘ │   │
│  └───────────────────────────────────┘   │
└─────────────────────────────────────────┘
│  [🏠] [📍] [⏱️] [📜] [👤]              │ ← Fixed bottom navigation
└─────────────────────────────────────────┘
```

### States
1. **Hidden**: Only handle bar visible (~48px)
2. **Partially Expanded**: Shows tracking status + metrics (~40% screen height)
3. **Expanded**: Shows all content (~70% screen height)

### Height Synchronization
- **Hidden**: Map takes ~90% of screen
- **Partially Expanded**: Map takes ~55% of screen
- **Expanded**: Map takes ~25% of screen
- Uses Spring animation for smooth transitions

---

## Components

### 1. Map Controls
- **Location**: 40x40px icons in top-right corner
- **Functions**:
  - `+` / `-`: Zoom in/out
  - `🔍`: Search
  - `🎯`: Center on current location
- **Style**: White background with shadow, Primary color icons

### 2. Tracking Status Pill
- **Content**: ✅ Tracking Enabled / ❌ Tracking Disabled / ⏸️ Paused
- **Action**: Click opens Settings
- **Style**: Rounded pill with PrimaryContainer background

### 3. Metrics Cards
- **Layout**: 3 horizontal cards
- **Content**:
  - Distance: Formatted as "X.XXkm" (e.g., "12.4km")
  - Duration: Formatted as "XhYYm" or "Xmin" (e.g., "3h25m")
  - Activity: "Walking", "Running", "Cycling", etc.
- **Empty values**: Displayed as "—"

### 4. Environment Cards
- **Layout**: Horizontal scroll with 4 cards
- **Parameters**:
  - Temperature (🌡): "22°C"
  - Wind (💨): "8km/h"
  - Humidity (☁): "50%"
  - Air Quality (🌫): "12µg/m³"
- **Empty values**: Displayed as "—"

---

## Data Formatting

### Distance
- **Format**: `X.XXkm`
- **Examples**: "12.4km", "0.5km", "150.25km"
- **Source**: `stringResource(R.string.daily_report_distance_km, distance / 1000.0)`

### Duration
- **Format**: 
  - `< 60 min`: "Xmin" (e.g., "45min")
  - `>= 60 min`: "Xh YYmin" (e.g., "3h25m")
- **Source**: `formatDuration(seconds: Long): String`

### Empty Values
- **Format**: "—" (em dash)
- **Source**: `stringResource(R.string.value_unavailable)`
- **Usage**: All metrics, environment data, and activity types

---

## Navigation Changes

### Removed Elements
- ✅ Header with time (9:41) and menu (⋮)
- ✅ Timeline button from Today's overview (duplicate)
- ✅ Planner button from bottom navigation (duplicate of map icon)
- ✅ Quick Actions block (functionality moved to profile toggle)
- ✅ Labels under bottom navigation icons

### Bottom Navigation
- **Icons only**: 🏠, 📍, ⏱️, 📜, 👤
- **Height**: 12-15% of screen
- **Style**: Fixed at bottom, white background with shadow
- **Active color**: Primary (#6366F1)
- **Inactive color**: OnSurfaceVariant (#9CA3AF)

---

## Technical Details

### Bottom Sheet Implementation
- **Component**: `BottomSheetScaffold` (Material 3)
- **State**: `rememberStandardBottomSheetState()`
- **Configuration**:
  - `skipHiddenState = false` (enables Hidden state)
  - `initialValue = SheetValue.Hidden`
  - `sheetPeekHeight = RgDimens.SheetPeekCollapsed`
- **Backdrop**: Semi-transparent overlay (rgba(0,0,0,0.5))
- **Handle**: Custom handle bar with "Pull to see details" text

### Map View
- **Component**: `MapView` (MapLibre)
- **Size**: Dynamic, synchronized with Bottom Sheet state
- **Animation**: Spring-based height transitions

### Performance Considerations
- All `collectAsState()` calls are **lifecycle-aware** using `LocalLifecycleOwner.current`
- Map polylines are updated efficiently (not fully recreated on each update)
- Bottom Sheet uses standard Material 3 components for optimal performance

---

## Files Modified

### Main Files
- `app/src/main/java/com/roadguide/app/feature/tracker/TrackerScreen.kt`
- `app/src/main/java/com/roadguide/app/AppNavHost.kt`

### Resources
- `app/src/main/res/values/strings.xml` (empty value formatting)

### Dependencies
- `androidx.compose.material3:material3` (BottomSheetScaffold)
- `org.maplibre.android:map-sdk` (MapLibre integration)

---

## Testing Recommendations

### UI Tests
1. **Bottom Sheet States**:
   - Test pull-to-reveal from Hidden to PartiallyExpanded
   - Test pull from PartiallyExpanded to Expanded
   - Test swipe down to return to Hidden
   - Test tap on tracking status to open PartiallyExpanded

2. **Map Behavior**:
   - Verify map takes 100% height when Bottom Sheet is Hidden
   - Verify smooth height transition when opening Bottom Sheet
   - Verify map controls are accessible and functional

3. **Data Formatting**:
   - Test empty values display as "—"
   - Test distance formatting (X.XXkm)
   - Test duration formatting (XhYYm / Xmin)

4. **Navigation**:
   - Verify bottom navigation icons are visible
   - Verify no duplicate navigation paths
   - Verify Planner is accessible only via map control

### Performance Tests
- Verify no UI jank during Bottom Sheet transitions
- Verify map rendering performance with dynamic height changes
- Verify memory usage with multiple state changes

---

## Known Issues & Limitations

1. **Build Environment**: Gradle build verification unavailable (JDK 17 not installed)
2. **Device Testing**: Android device testing not performed (no available device/emulator)
3. **Background Testing**: Background tracking and process death testing not implemented
4. **Static Analysis**: Only outdated lint report available

---

## Version Information

- **Last Updated**: After UI Redesign implementation
- **Related Tasks**: redisign-1.md, redisign-2.md, redisign-3.md
- **Documentation Status**: ✅ Complete for UI changes

---

## Contacts & References

- **Design Decisions**: See `task/redisign-*.md` files
- **Audit Reports**: See `docs/audit/` directory
- **Project Knowledge**: See `docs/project-knowledge/` directory