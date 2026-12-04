# OnMyWay — UI Redesign Implementation Plan

> **For the coding agent (Gemini in Android Studio). The owner is AWAY while you run this.**
> Design source: the "OnMyWay app screens" design canvas (7 phone screens, 390×844).
> Every value you need — colors, type, sizes, copy — is written in this file. You do not need the canvas.
> This plan works **inside** the rules of `AGENTS.md` and `ARCHITECTURE_IMPROVEMENTS.md`. Where this file is more specific, follow this file.

---

## 0. Unattended working rules (read first)

1. **Never stop to ask a question.** Every decision is made in this file. If something is truly ambiguous, choose the simplest option that matches the design, write one line about it in `docs/decisions/ui_redesign_notes.md`, and continue.
2. **Never get stuck.** If the same build error survives 3 fix attempts in one sub-step, take the documented fallback for that step (each risky step lists one), note it in `docs/decisions/ui_redesign_notes.md`, and move on.
3. Work **phase by phase, in order**. After each phase run its **Verify** commands. Fix failures before moving on.
4. **Git pre-flight (once, before Phase 1)**: run `git status`. If any file **outside** `OnMyWay/OnMyWay/` is staged (for example `../gradle/...`), unstage it with `git restore --staged <path>` — never delete it, never commit it. A `git commit` takes everything that is staged, so this must be clean first.
   **Git**: if the current branch is `develop`, create `feature/ui-redesign` from it. Commit after each phase: `ui: phase N — <title>`. Stage files **by explicit path only** (never `git add .` / `-A`). **Never push, merge, rebase or delete branches.** Never commit `iosApp/iosApp.xcodeproj/project.pbxproj`, `local.properties`, `Secrets.xcconfig`, or anything outside `OnMyWay/OnMyWay/`.
5. **Never create, edit or delete files outside `OnMyWay/OnMyWay/`** (the folder with `settings.gradle.kts`). Never create Gradle files anywhere else.
6. Do **not** change: library versions, `domain/`, `data/`, `core/database`, `core/network`, `core/di/` (except where a phase says so), `AGENTS.md`, `ARCHITECTURE_IMPROVEMENTS.md`.
7. **No fake business logic.** Sample people/routes/times exist **only** in preview fixture files (Phase 2 rule). The running app shows the designed **empty states** until repositories are implemented later.
8. Units: a design **px = dp**, a font **px = sp**. Minimum touch target **48.dp** even where the design shows 44.
9. All paths below are relative to `OnMyWay/OnMyWay/`. `<common>` = `shared/src/commonMain/kotlin/org/onmyway/project`.

### Verify commands (used by every phase)

```bash
./gradlew :shared:compileCommonMainKotlinMetadata
./gradlew :androidApp:assembleDebug
./gradlew :shared:compileKotlinIosArm64
./gradlew :shared:testAndroidHostTest
```
(Do not run `iosSimulatorArm64Test` — this Mac is Intel and cannot run it.)

---

## 1. The design in one paragraph

Dark "route map" headers and hero cards (`ink` #10131C) with an **electric-lime** accent (#C6F432) for *your* ride and primary actions on dark; white rounded cards on a cool light-grey page (#EEF0F4); **Sora** for headings and numerals, **Inter** for everything else; **ride offers = lime pill with dark text**, **ride requests = deep violet pill with white text**; a floating white bottom bar with the selected tab as a dark pill. Home ("Today") leads with *today's commute*. Copy is friendly and short; privacy notes appear wherever exact location/phone could be expected.

---

## Phase 1 — Fonts and design tokens

### 1.1 Fonts (already in the project)

These files were added for you — do not download anything:

```
shared/src/commonMain/composeResources/font/sora_semibold.ttf
shared/src/commonMain/composeResources/font/sora_bold.ttf
shared/src/commonMain/composeResources/font/inter_regular.ttf
shared/src/commonMain/composeResources/font/inter_medium.ttf
shared/src/commonMain/composeResources/font/inter_semibold.ttf
shared/src/commonMain/composeResources/font/inter_bold.ttf
docs/licenses/Sora-OFL.txt
docs/licenses/Inter-OFL.txt
```

They generate accessors `Res.font.sora_bold` etc. in package `onmyway.shared.generated.resources`.
**Fallback** (only if resource generation fails 3 times): use `FontFamily.SansSerif` for both families and note it.

### 1.2 Colors — replace `<common>/core/designsystem/theme/` contents

Create `OmwColors.kt`:

```kotlin
package org.onmyway.project.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class OmwColors(
    // Dark surfaces
    val ink: Color = Color(0xFF10131C),          // dark headers, primary button on light, text
    val inkRaised: Color = Color(0xFF1B2030),    // cards on dark, icon buttons on dark
    val inkSunken: Color = Color(0xFF141824),    // map tiles inside dark cards
    val inkLine: Color = Color(0xFF2A3042),      // borders on dark, empty seat segment
    val inkOutline: Color = Color(0xFF3A4156),   // outline buttons on dark
    val onInk: Color = Color(0xFFFFFFFF),
    val onInkMuted: Color = Color(0xFFA3A9B8),   // secondary text on dark
    val mapStreet: Color = Color(0xFF232938),    // street lines in small maps
    val mapStreetLarge: Color = Color(0xFF1B2030), // street lines in full-width maps
    // Light surfaces
    val background: Color = Color(0xFFEEF0F4),
    val surface: Color = Color(0xFFFFFFFF),
    val line: Color = Color(0xFFE1E4EA),
    val lineStrong: Color = Color(0xFFD5D9E1),
    val dashed: Color = Color(0xFFB9BFCC),
    val text: Color = Color(0xFF10131C),
    val textMuted: Color = Color(0xFF5E6474),
    // Accents
    val lime: Color = Color(0xFFC6F432),         // offers, your ride, primary on dark
    val onLime: Color = Color(0xFF10131C),
    val violet: Color = Color(0xFF2E2A6B),       // requests
    val onViolet: Color = Color(0xFFFFFFFF),
    val violetSoft: Color = Color(0xFFE4E2FA),   // request avatars, info banners
    val violetMid: Color = Color(0xFF8D89D6),    // "in review" progress segment
    val coralSoft: Color = Color(0xFFFFE3D6),    // third avatar tone
    val onCoralSoft: Color = Color(0xFF8A2E0E),
    val danger: Color = Color(0xFFB42318),       // sign out
)

val LocalOmwColors = staticCompositionLocalOf { OmwColors() }
```

### 1.3 Typography — `OmwTypography.kt`

```kotlin
package org.onmyway.project.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import onmyway.shared.generated.resources.Res
import onmyway.shared.generated.resources.inter_bold
import onmyway.shared.generated.resources.inter_medium
import onmyway.shared.generated.resources.inter_regular
import onmyway.shared.generated.resources.inter_semibold
import onmyway.shared.generated.resources.sora_bold
import onmyway.shared.generated.resources.sora_semibold
import org.jetbrains.compose.resources.Font

@Immutable
data class OmwTypography(
    val display: TextStyle,      // Sora Bold 36/39, -0.035em   (Welcome headline)
    val timeHero: TextStyle,     // Sora Bold 34/34, -0.03em    ("8:05")
    val titleL: TextStyle,       // Sora Bold 26/32, -0.02em    (screen titles on dark)
    val titleM: TextStyle,       // Sora Bold 24/29, -0.025em   (detail title, form title)
    val titleS: TextStyle,       // Sora SemiBold 17/22         (section headers)
    val titleXS: TextStyle,      // Sora SemiBold 19/24         (offer summary)
    val numeral: TextStyle,      // Sora SemiBold 17/22         (times, counts in cards)
    val numeralL: TextStyle,     // Sora Bold 20/24             (stats, seat stepper)
    val brand: TextStyle,        // Sora Bold 20, -0.02em       (wordmark)
    val bodyL: TextStyle,        // Inter Regular 15/22
    val body: TextStyle,         // Inter Regular 14/20
    val bodyStrong: TextStyle,   // Inter SemiBold 14/20
    val bodyStrongL: TextStyle,  // Inter SemiBold 16/22
    val label: TextStyle,        // Inter Regular 12/16
    val labelStrong: TextStyle,  // Inter SemiBold 12/16
    val labelBold: TextStyle,    // Inter Bold 12/16           (pills)
    val overline: TextStyle,     // Inter SemiBold 12/16, +0.04em, UPPERCASE text
    val fieldLabel: TextStyle,   // Inter SemiBold 11/14
    val caption: TextStyle,      // Inter Regular 11/14
    val button: TextStyle,       // Inter Bold 15/20
    val buttonS: TextStyle,      // Inter SemiBold 14/20
)

val LocalOmwTypography = staticCompositionLocalOf<OmwTypography> { error("OmwTypography not provided") }

@Composable
fun rememberOmwTypography(): OmwTypography {
    val sora = FontFamily(Font(Res.font.sora_semibold, FontWeight.SemiBold), Font(Res.font.sora_bold, FontWeight.Bold))
    val inter = FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal), Font(Res.font.inter_medium, FontWeight.Medium),
        Font(Res.font.inter_semibold, FontWeight.SemiBold), Font(Res.font.inter_bold, FontWeight.Bold),
    )
    fun s(f: FontFamily, w: FontWeight, size: Int, line: Int, track: Double = 0.0) =
        TextStyle(fontFamily = f, fontWeight = w, fontSize = size.sp, lineHeight = line.sp, letterSpacing = track.em)
    return OmwTypography(
        display = s(sora, FontWeight.Bold, 36, 39, -0.035),
        timeHero = s(sora, FontWeight.Bold, 34, 34, -0.03),
        titleL = s(sora, FontWeight.Bold, 26, 32, -0.02),
        titleM = s(sora, FontWeight.Bold, 24, 29, -0.025),
        titleS = s(sora, FontWeight.SemiBold, 17, 22),
        titleXS = s(sora, FontWeight.SemiBold, 19, 24),
        numeral = s(sora, FontWeight.SemiBold, 17, 22),
        numeralL = s(sora, FontWeight.Bold, 20, 24),
        brand = s(sora, FontWeight.Bold, 20, 24, -0.02),
        bodyL = s(inter, FontWeight.Normal, 15, 22),
        body = s(inter, FontWeight.Normal, 14, 20),
        bodyStrong = s(inter, FontWeight.SemiBold, 14, 20),
        bodyStrongL = s(inter, FontWeight.SemiBold, 16, 22),
        label = s(inter, FontWeight.Normal, 12, 16),
        labelStrong = s(inter, FontWeight.SemiBold, 12, 16),
        labelBold = s(inter, FontWeight.Bold, 12, 16),
        overline = s(inter, FontWeight.SemiBold, 12, 16, 0.04),
        fieldLabel = s(inter, FontWeight.SemiBold, 11, 14),
        caption = s(inter, FontWeight.Normal, 11, 14),
        button = s(inter, FontWeight.Bold, 15, 20),
        buttonS = s(inter, FontWeight.SemiBold, 14, 20),
    )
}
```

### 1.4 Shapes and spacing

`OmwShapes.kt`:

```kotlin
object OmwShapes {
    val pill = RoundedCornerShape(percent = 50)
    val cardL = RoundedCornerShape(24.dp)       // big cards, request cards
    val card = RoundedCornerShape(20.dp)        // list rows, form cards
    val cardS = RoundedCornerShape(18.dp)       // stat tiles, large buttons (56dp tall)
    val button = RoundedCornerShape(16.dp)      // 48dp buttons, week day tiles
    val small = RoundedCornerShape(12.dp)       // icon tiles, stepper buttons
    val darkHeader = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
    val sheetTop = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val bubbleTheirs = RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)  // TL, TR, BR, BL
    val bubbleMine = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
}
```

Replace `<common>/core/designsystem/spacing/Spacing.kt` (keep the existing names so nothing breaks, add the rest):

```kotlin
object Spacing {
    val xs: Dp = 4.dp; val sm: Dp = 8.dp; val md: Dp = 16.dp; val lg: Dp = 24.dp; val xl: Dp = 32.dp
    val s2 = 2.dp; val s6 = 6.dp; val s10 = 10.dp; val s12 = 12.dp; val s14 = 14.dp
    val s18 = 18.dp; val s20 = 20.dp; val s22 = 22.dp; val s28 = 28.dp
    val screen = 20.dp           // horizontal screen padding
    val bottomBarClearance = 96.dp // bottom content padding on screens with the floating bar
}
```

### 1.5 Theme — replace `OnMyWayTheme.kt`

```kotlin
object OmwTheme {
    val colors: OmwColors @Composable get() = LocalOmwColors.current
    val type: OmwTypography @Composable get() = LocalOmwTypography.current
}

@Composable
fun OnMyWayTheme(content: @Composable () -> Unit) {
    val colors = OmwColors()
    val type = rememberOmwTypography()
    CompositionLocalProvider(LocalOmwColors provides colors, LocalOmwTypography provides type) {
        MaterialTheme(
            colorScheme = lightColorScheme(
                primary = colors.ink, onPrimary = colors.onInk,
                secondary = colors.lime, onSecondary = colors.onLime,
                tertiary = colors.violet, onTertiary = colors.onViolet,
                background = colors.background, onBackground = colors.text,
                surface = colors.surface, onSurface = colors.text,
                surfaceVariant = colors.background, onSurfaceVariant = colors.textMuted,
                outline = colors.line, error = colors.danger,
            ),
            typography = Typography(
                bodyLarge = type.bodyL, bodyMedium = type.body, bodySmall = type.label,
                titleLarge = type.titleL, titleMedium = type.titleS, labelLarge = type.button,
            ),
            content = content,
        )
    }
}
```
Light theme only (no dark mode in this release). Remove the old `darkTheme` parameter and fix callers.

**Rule for all later phases:** feature code uses only `OmwTheme.colors.*`, `OmwTheme.type.*`, `OmwShapes.*`, `Spacing.*`. No `Color(0x…)`, no raw `.sp`, no raw corner radii in feature packages. (A literal `dp` for a component's fixed size, e.g. `size(48.dp)`, is fine.)

### Verify
Verify commands pass. Commit `ui: phase 1 — fonts and design tokens`.

---

## Phase 2 — Presentation base, preview rule, architecture test

### 2.1 MVI base — `<common>/core/presentation/MviViewModel.kt`

```kotlin
abstract class MviViewModel<S, I, E>(initialState: S) : ViewModel() {
    private val _uiState = MutableStateFlow(initialState)
    val uiState: StateFlow<S> = _uiState.asStateFlow()
    private val _effects = Channel<E>(Channel.BUFFERED)
    val effects: Flow<E> = _effects.receiveAsFlow()
    abstract fun onIntent(intent: I)
    protected fun setState(reduce: S.() -> S) = _uiState.update(reduce)
    protected val currentState: S get() = _uiState.value
    protected fun sendEffect(effect: E) { viewModelScope.launch { _effects.send(effect) } }
}
```

ViewModels in this plan have **no constructor dependencies yet**. Create them in the route composable with
`androidx.lifecycle.viewmodel.compose.viewModel { XViewModel() }` (already on the classpath). Do **not** add `koin-compose-viewmodel`; Koin registration comes when repositories exist.

### 2.2 Screen pattern (every screen follows it)

For feature `<name>` in `<common>/feature/<name>/presentation/`:

```
<Name>UiState.kt   data class, immutable, UI models only (no domain/entity types needed yet)
<Name>UiIntent.kt  sealed interface
<Name>UiEffect.kt  sealed interface (navigation and one-off events)
<Name>ViewModel.kt : MviViewModel<…>
<Name>Screen.kt    @Composable fun <Name>Route(navigate…) + @Composable fun <Name>Screen(state, onIntent)
preview/<Name>PreviewData.kt     sample UiState values (fixtures)
preview/<Name>ScreenPreviews.kt  @Preview functions
```

- `<Name>Screen(state, onIntent)` is **stateless**: it renders `state` and calls `onIntent`. No ViewModel, no navigation inside.
- `<Name>Route` gets the ViewModel, collects `uiState` with `collectAsStateWithLifecycle()` (from `lifecycle-runtime-compose`, already present; fallback `collectAsState()`), collects `effects` in `LaunchedEffect(Unit)` and calls navigation lambdas.
- Intents that need a backend (request seat, approve, send message…) are declared, handled with `// TODO(feature-<name>): call use case` and **do not change state** — except where this file says the state change is pure UI (toggles, form fields).
- `@Preview` import: `androidx.compose.ui.tooling.preview.Preview`. Every preview wraps content in `OnMyWayTheme { }`. Each screen gets at least: a **filled** preview (fixtures) and an **empty** preview (initial state).

### 2.3 Architecture rule (Konsist) — add to `shared/src/androidHostTest/kotlin/org/onmyway/project/architecture/LayerRulesTest.kt`

7. Files **outside** packages matching `..presentation.preview..` must not import anything from `..presentation.preview..`.
8. Files in `org.onmyway.project.feature..` must not contain `Color(0x` (use `OmwTheme.colors`). Implement as a text check on the file's text (`file.text.contains("Color(0x")`).

### Verify
Verify commands pass (Konsist tests included). Commit `ui: phase 2 — presentation base`.

---

## Phase 3 — Shared components (`<common>/core/designsystem/components/`)

One file per component. Each gets a `@Preview` in the same file. Sizes are exact.

### 3.1 `OmwButton.kt`

```kotlin
enum class OmwButtonStyle { Primary, Accent, Secondary, OnDarkOutline, Soft }
@Composable fun OmwButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    style: OmwButtonStyle = OmwButtonStyle.Primary, large: Boolean = false,
    leadingIcon: ImageVector? = null, enabled: Boolean = true)
```
| style | container | content | border |
|---|---|---|---|
| Primary (main action on light pages) | `ink` | `onInk` | none |
| Accent (main action on dark surfaces) | `lime` | `onLime` | none |
| Secondary (Decline etc.) | `surface` | `text` | 1.dp `lineStrong` |
| OnDarkOutline (Message on dark) | transparent | `onInk` | 1.dp `inkOutline` |
| Soft (secondary on white cards) | `background` | `text` | none |

Height `48.dp` (`large = true` → `56.dp`); shape `OmwShapes.button` (`large` → `OmwShapes.cardS`); text `type.button` (`large`) / `type.buttonS`; icon 18.dp, 8.dp gap; full width when the caller passes `Modifier.fillMaxWidth()`.

### 3.2 `OmwPill.kt` — badges

```kotlin
enum class PillTone { Lime, Violet, Ink, Neutral, VioletSoft }
@Composable fun OmwPill(text: String, tone: PillTone, modifier: Modifier = Modifier)
```
Lime = `lime`/`onLime`; Violet = `violet`/`onViolet`; Ink = `ink`/`onInk`; Neutral = `background`/`text`; VioletSoft = `violetSoft`/`violet`.
Padding 10×5 dp, shape `pill`, text `labelBold` (Neutral uses `label` + Medium weight via `copy(fontWeight = FontWeight.Medium)`).
Helpers: `OfferPill()` = Lime "Offer", `RequestPill()` = Violet "Request".

### 3.3 `OmwAvatar.kt`

```kotlin
enum class AvatarTone { Lime, Violet, Coral, White }
@Composable fun OmwAvatar(initials: String, size: Dp, tone: AvatarTone, modifier: Modifier = Modifier,
    ringColor: Color? = null)
```
Circle; Lime = `lime`/`onLime`; Violet = `violetSoft`/`violet`; Coral = `coralSoft`/`onCoralSoft`; White = `surface`/`text`. Text: Inter Bold at `size * 0.33` (≥ 11.sp); for size ≥ 48 use Sora Bold. `ringColor` draws a 2.dp border (used in stacks).
`@Composable fun AvatarStack(avatars: List<Pair<String, AvatarTone>>, size: Dp = 30.dp, ringColor: Color)` — overlap −8.dp.
Tone rule for real data later: offers/your driver → Lime, requests → Violet, others → Coral.

### 3.4 `DarkHeader.kt`

```kotlin
@Composable fun DarkHeader(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit)
```
`ink` background, shape `darkHeader`, `windowInsetsPadding(WindowInsets.statusBars)`, padding start/end 20, top 20, bottom 22, vertical spacing 16–18 (param `spacing: Dp = 18.dp`).

### 3.5 `OmwCard.kt`

`OmwCard(modifier, shape = OmwShapes.card, padding = PaddingValues(14.dp), onClick: (() -> Unit)? = null, content)` — `surface`, no border, no shadow. `DarkCard(...)` — `inkRaised` + 1.dp `inkLine` border, shape `cardL` (26.dp in the Today hero: pass a shape).

### 3.6 `RouteMapArt.kt` — decorative map (real maps come later)

```kotlin
@Composable fun RouteMapArt(modifier: Modifier, style: RouteMapStyle, showPickupArea: Boolean = false)
enum class RouteMapStyle { Compact, Full }
```
Draw with `Canvas`, coordinates as fractions of width `w` / height `h`:
- Background: Compact = `inkSunken`; Full = `ink`.
- Streets: horizontal lines at `0.28h` and `0.74h`, vertical at `0.22w` and `0.70w`, stroke 10.dp (Compact, color `mapStreet`) or 16.dp (Full, color `mapStreetLarge`). Full also draws a diagonal `(0, 0.54h)→(w, 0.43h)` stroke 26.dp `mapStreetLarge`.
- Route: cubic path start `(0.11w, 0.76h)`, `cubicTo((0.28w,0.74h),(0.31w,0.46h),(0.50w,0.44h))`, `cubicTo((0.70w,0.42h),(0.80w,0.28h),(0.89w,0.22h))`; stroke 4.dp (Full 5.dp) `lime`, round caps.
- Pickup: Compact = circle r 8.dp fill `ink`, stroke 3.dp `lime` at start. Full with `showPickupArea` = circle r 50.dp at start, fill `lime` α 0.10, dashed stroke 1.dp `lime` α 0.6 (`PathEffect.dashPathEffect(floatArrayOf(10f, 10f))`).
- Destination: rounded square 16.dp (Full 22.dp), radius 4.dp (6.dp), `onInk`, centred at route end.
- `semantics { contentDescription = "Route map" }` is NOT wanted: mark it decorative (`clearAndSetSemantics {}`).
Overlay labels (pickup/destination names, "Pickup area · approx.") are placed by the screen in a `Box`, not by this component.

### 3.7 `FloatingBottomBar.kt`

```kotlin
enum class TopLevelTab(val label: String) { Today("Today"), Rides("Rides"), Chats("Chats"), You("You") }
@Composable fun FloatingBottomBar(selected: TopLevelTab, onSelect: (TopLevelTab) -> Unit, modifier: Modifier = Modifier)
```
- Floating: horizontal margin 12.dp, bottom margin 14.dp + `navigationBars` inset; height 64.dp; `surface`; shape 24.dp; shadow: `Modifier.shadow(24.dp, RoundedCornerShape(24.dp), ambientColor = ink.copy(alpha = 0.10f), spotColor = ink.copy(alpha = 0.10f))`; inner padding 8.dp; 4 equal cells.
- Selected cell: `ink` fill, shape 16.dp, icon 18.dp tinted `lime` + label `labelStrong` `onInk`, 6.dp gap.
- Unselected cell: icon only 22.dp tinted `textMuted`, `contentDescription = label`.
- Icons (stroke style, draw with `ImageVector.Builder` in `core/designsystem/icons/OmwIcons.kt`, 24×24 viewport, stroke width 1.8–2, round caps/joins):
  - Today/home: `M3 11 L12 4 L21 11 V20 A1 1 0 0 1 20 21 H15 V15 H9 V21 H4 A1 1 0 0 1 3 20 Z`
  - Rides/car: `M5 17 H19 L17.5 10.5 A2 2 0 0 0 15.6 9 H8.4 A2 2 0 0 0 6.5 10.5 Z` + circles r1.5 at (7.5,17.5) and (16.5,17.5)
  - Chats: `M21 12 A8 8 0 0 1 9.4 19.1 L4 20 L5 15.4 A8 8 0 1 1 21 12 Z`
  - You/person: circle r4 at (12,8) + `M4 21 C5.5 17 8.5 15 12 15 S18.5 17 20 21`
  - Also add (same file): Bell, Back (`M15 18 L9 12 L15 6`), Close (two diagonals), Plus, Send (`M22 2 L11 13` + `M22 2 L15 22 L11 13 L2 9 Z`), Shield (`M12 3 L20 6 V12 C20 16.5 16.6 20.4 12 21 C7.4 20.4 4 16.5 4 12 V6 Z`), Check (`M5 12 L10 17 L19 7`), Clock (circle r8 + `M12 8 V12 L14.5 14`), IdCard (rect 3,6 18×12 r2 + circle r2 at 9,12 + `M14 11 H18 M14 14 H17`), Lock (rect 4,11 16×10 r2 + `M8 11 V7 A4 4 0 0 1 16 7 V11`), SignOut (`M9 21 H5 A2 2 0 0 1 3 19 V5 A2 2 0 0 1 5 3 H9` + `M16 17 L21 12 L16 7 M21 12 H9`), Info (circle r9 + `M12 8 V13 M12 16.5 V17`), Chevron (`M9 6 L15 12 L9 18`), Person (circle r3.5 at 12,7 + `M5 21 C6.2 17 8.8 15 12 15 S17.8 17 19 21`), Logo (circle r2.5 at 6,18; `M8.5 18 H15 A3.5 3.5 0 0 0 15 11 H9 A3.5 3.5 0 0 1 9 4 H15.5`; circle r2.5 at 18,4).
  - **Fallback**: if arc commands give trouble, approximate arcs with `cubicTo`/`lineTo`. Never use emoji.

### 3.8 Smaller components (one file each)

| Component | Spec |
|---|---|
| `SectionHeader(title, modifier, action: (@Composable () -> Unit)? = null)` | `titleS`, space-between row, centered vertically |
| `PrivacyNote(text, modifier, onDark = false)` | `label`, `textMuted` (`onInkMuted` on dark), line height 18, no background |
| `InfoRow(label, value)` | row space-between; label `body` `textMuted`, value `bodyStrong` |
| `StatTile(label, value, onDark: Boolean)` | padding 12; value `numeral` (or `numeralL` when `big = true`); label `caption`/`label` muted; bg `surface` (light) or `inkRaised` (dark); shape `cardS` |
| `FieldCard(label, value, onValueChange, modifier, numeric = false, leading: (@Composable () -> Unit)? = null)` | `surface`, shape `card`, padding 12×16; label `fieldLabel` `textMuted`; `BasicTextField` text `bodyStrong` size 15sp (numeric → `numeral`); `semantics` label = label text |
| `DayToggleRow(days: List<DayToggleUi>, onToggle: (DayOfWeek) -> Unit)` | 7 equal circles 40.dp (touch 48.dp), gap 6; on = `lime`/`onLime`, off = `background`/`textMuted`; letter M T W T F S S, `labelBold`; `contentDescription` full day name; `toggleable` semantics |
| `WeekStrip(days: List<WeekDayUi>)` | 5 equal tiles 52.dp tall, gap 8, shape `button`; top line day `label` muted, bottom line status `labelBold` 13sp. Styles: Done = `surface`, status `text`; Today = `ink`, day `onInkMuted`, status "Today" `lime`; Upcoming = `surface` + 1.dp **dashed** `dashed` border (`drawBehind` with dash path effect), status = time text |
| `Stepper(value, onDecrement, onIncrement, min, max)` | row space-between; minus button 44×36 `background`, plus button 44×36 `ink` with `lime` "+"; value `numeralL`; disable at bounds |
| `SeatMeter(total, taken)` | `total` segments in a 132.dp-wide row, gap 6, height 10, radius 5; taken = `lime`, open = `inkLine` |
| `VerificationProgress(steps: List<StepState>)` | 4 equal segments height 8, gap 4, radius 4: Done `ink`, InReview `violetMid`, Todo `line` |
| `VerificationRow(icon, title, subtitle?, status: VerificationRowStatus, onAdd: (() -> Unit)?)` | 36.dp icon tile (`small` shape): Done = `ink` tile + `lime` check, status text "Verified" `labelStrong` `textMuted`; InReview = `violetSoft` tile + `violet` clock, status "In review" `violet`; Todo = `background` tile + `text` icon, trailing `ink` pill button "Add" (height 32, padding 12, `onInk`, `labelStrong`). Top divider 1.dp `background` |
| `MessageBubble(text, mine: Boolean)` | max width 272.dp; mine = `ink` bg `onInk` text, `bubbleMine`, aligned end; theirs = `surface` bg `text`, `bubbleTheirs`, aligned start; padding 14×11; `body` with line height 20 |
| `MessageMeta(text, mine)` | `caption` `textMuted`, aligned same side, 4.dp below bubble |
| `SystemPill(text)` | centered `OmwPill` tone Lime with `labelStrong` |
| `QuickReplyChip(text, onClick)` | height 36 (touch 48), padding 14, `surface`, `pill`, `labelStrong` |
| `ChatComposer(value, onValueChange, onSend, placeholder)` | row: field height 52, `surface`, `pill`, padding 18, `body`; send button 52.dp circle `ink` with `lime` Send icon, `contentDescription = "Send"` |
| `IconCircleButton(icon, contentDescription, onClick, onDark: Boolean)` | 44.dp visual / 48.dp touch circle; onDark = `inkRaised` + 1.dp `inkLine` border + `onInk` icon; light = `surface` + `text` icon. Optional `badge: Boolean` → 8.dp `lime` dot at top-end offset (10, 11) |

### Verify
Verify commands pass; open the component previews once in Android Studio if you can. Commit `ui: phase 3 — design system components`.

---

## Phase 4 — Navigation shell

### 4.1 Routes — `<common>/navigation/AppNavigation.kt`

Keep existing objects and add:

```kotlin
@Serializable data class PostDetail(val postId: String) : Route
@Serializable data object MyRides : Route
@Serializable data class ChatThread(val roomId: String) : Route
```

### 4.2 `AppNavHost.kt`

- Start destination: `Route.Splash`.
- Top-level destinations (show `FloatingBottomBar`): `Home` → Today tab, `MyRides` → Rides, `ChatList` → Chats, `Profile` → You.
- Structure:

```kotlin
val backStack by navController.currentBackStackEntryAsState()
val tab = when {
    backStack?.destination?.hasRoute(Route.Home::class) == true -> TopLevelTab.Today
    backStack?.destination?.hasRoute(Route.MyRides::class) == true -> TopLevelTab.Rides
    backStack?.destination?.hasRoute(Route.ChatList::class) == true -> TopLevelTab.Chats
    backStack?.destination?.hasRoute(Route.Profile::class) == true -> TopLevelTab.You
    else -> null
}
Box(Modifier.fillMaxSize().background(OmwTheme.colors.background)) {
    NavHost(navController, startDestination = Route.Splash) { /* destinations */ }
    if (tab != null) FloatingBottomBar(selected = tab, onSelect = { navigateToTab(navController, it) },
        modifier = Modifier.align(Alignment.BottomCenter))
}
```
`navigateToTab`: `navController.navigate(route) { popUpTo(Route.Home) { saveState = true }; launchSingleTop = true; restoreState = true }`.
**Fallback** if `hasRoute` is unavailable: compare `destination?.route?.startsWith("<qualified class name>")`.

- Destinations → routes: `Splash`→`SplashRoute(onDone = { navigate(Auth) popUpTo Splash inclusive })`; `Auth`→`WelcomeRoute(onSignedIn = { navigate(Home) popUpTo Auth inclusive })`; `Home`→`TodayRoute(...)`; `PostDetail`→`PostDetailRoute(postId = it.toRoute<Route.PostDetail>().postId, ...)`; `CreatePost`→`CreatePostRoute(onClose = popBackStack)`; `MyRides`→`MyRidesRoute(...)`; `ChatList`→`ChatListRoute(...)`; `ChatThread`→`ChatThreadRoute(roomId, ...)`; `Profile`→`ProfileRoute(...)`; `VerificationCenter` keeps its placeholder screen (restyle: `background` page, `titleM` title "Verification", `PrivacyNote` "Document upload is coming soon.").
- Sign-in wiring stays as today (`// TODO(auth): route by SessionState`). `WelcomeRoute`'s buttons only emit `TODO` intents, so **on a device the app stops at Welcome — that is expected**. Do not add any bypass or debug shortcut. The owner reviews every other screen through its `@Preview`s.

### 4.3 Android system bars

In `androidApp/.../MainActivity.kt`: `enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))`. Most screens start with a dark header. (Known gap: on Create Post the status-bar icons are light on a light page; leave a `// TODO(ui): per-screen status bar style` in `CreatePostScreen.kt`.)

### Verify
Verify commands pass. Commit `ui: phase 4 — navigation shell`.

---

## Phase 5 — Screens

Build them in this order. For each: files per §2.2, layout top → bottom, exact copy in quotes, interactions, empty state, previews. Sample data for previews is given under **Fixtures** — put it only in `preview/<Name>PreviewData.kt`.

### 5.1 Splash — `feature/splash`
Full-screen `ink`; centred logo tile 64.dp (`lime`, shape 20.dp, Logo icon 36.dp `onLime`) above wordmark "OnMyWay" (`brand`, `onInk`), 12.dp gap. `SplashViewModel` emits `NavigateNext` after 600 ms (`delay` in `viewModelScope`). No state fields besides `Unit`-like `SplashUiState` object.

### 5.2 Welcome — `feature/auth` (`WelcomeScreen`, `WelcomeViewModel`)
State: `isSigningIn: Boolean = false`, `errorMessage: String? = null`. Intents: `GoogleClicked`, `AppleClicked` (both `TODO(feature-auth)`), `ErrorDismissed`. Effect: `SignedIn`.

Layout (`ink` page, `statusBars` + `navigationBars` insets, column):
1. Top row, padding 28 start/top: logo tile 36.dp (`lime`, shape 12.dp, Logo icon 22.dp `onLime`) + 10.dp + "OnMyWay" `brand` `onInk`.
2. 32.dp gap, then hero `Box` full width, height 300.dp: `RouteMapArt(Full)` without pickup area, plus three overlays:
   - Chip at (start 24, top 196): `inkRaised` pill, 1.dp `inkLine` border, padding 5/12/5/5: avatar 28 Violet "SM" + "Sana joins at 8:05" (`labelStrong` `onInk`).
   - Chip at (start 150, top 104): avatar 28 Lime "HR" + "Hamza · 2 seats".
   - Text at (end 22, top 70): "Blue Area" `labelStrong` `onInkMuted`.
   *(These three overlays are illustration, not data: keep them as literal strings in `WelcomeScreen.kt` with a comment `// illustration copy`.)*
3. Padding 28 horizontal, top 8: headline `display` `onInk`, three lines: "Same route." / "Same time." / "Ride together." — last line `lime` (use `buildAnnotatedString`). 14.dp gap. Body `bodyL` `onInkMuted`: "Meet verified commuters going your way every morning. Share fuel costs your way, no fares, no middleman."
4. Spacer weight 1. Bottom block padding 28 horizontal, bottom 30, gap 12:
   - `OmwButton("Continue with Google", style = Accent, large = true)` with a 18.dp Google "G" glyph (single-color `onLime`, path from the design is optional — a plain "G" in `button` style is acceptable).
   - `OmwButton("Continue with Apple", style = OnDarkOutline, large = true)`.
   - `PrivacyNote(onDark = true)`, centred: "Your phone number and home address are never shown to other members."
   - When `isSigningIn`, replace button text with a 20.dp `CircularProgressIndicator` in the content color.

### 5.3 Today (Home) — `feature/home` (`TodayScreen`, `TodayViewModel`)

UI models (in `TodayUiState.kt`):

```kotlin
data class TodayUiState(
    val dateLabel: String = "",            // "Thursday, 4 December"
    val greetingName: String = "",         // "Ammad"
    val hasUnreadNotifications: Boolean = false,
    val todayRide: TodayRideUi? = null,
    val week: List<WeekDayUi> = emptyList(),
    val nearby: List<NearbyPostUi> = emptyList(),
    val arrivedSent: Boolean = false,
)
data class TodayRideUi(val leaveTime: String, val inLabel: String, val pickupLabel: String, val dropOffLabel: String,
    val arriveTime: String, val driverInitials: String, val driverLine: String, val carLine: String,
    val riders: List<Pair<String, AvatarTone>>, val roomId: String)
enum class WeekDayStatus { Done, Today, Upcoming, None }
data class WeekDayUi(val dayShort: String, val status: WeekDayStatus, val statusText: String)
data class NearbyPostUi(val postId: String, val initials: String, val isOffer: Boolean, val title: String, val subtitle: String)
```
Intents: `NotificationsClicked`, `MessageDriverClicked`, `ArrivedClicked`, `PostRouteClicked`, `NearbyPostClicked(postId)`, `FindRideClicked`. Effects: `OpenChat(roomId)`, `OpenPost(postId)`, `OpenCreatePost`.
`ArrivedClicked` → `setState { copy(arrivedSent = !arrivedSent) }` plus `// TODO(feature-home): notify driver via chat use case`.
Initial state (runtime): `dateLabel` = today's date formatted from `kotlin.time.Clock.System` + `kotlinx.datetime` (`"<DayOfWeek>, <day> <Month>"`, English names), everything else empty.

Layout (`background` page, vertical scroll, bottom padding `Spacing.bottomBarClearance`):
1. **DarkHeader** (spacing 18):
   - Row: column [dateLabel `label` `onInkMuted`; "Morning, $greetingName" (or "Good morning" when name empty) `titleL` `onInk`, 3.dp gap] + `IconCircleButton(Bell, "Notifications", onDark = true, badge = hasUnreadNotifications)`.
   - **Hero card** (`DarkCard`, shape 26.dp, padding 16, gap 14) when `todayRide != null`:
     - Row space-between, top-aligned: column [overline "TODAY'S RIDE" `onInkMuted`; 4.dp; `leaveTime` `timeHero` `onInk` + 8.dp + `inLabel` (e.g. "in 14 min") `bodyStrongL` `lime`, baseline-aligned] + `OmwPill("Confirmed", Lime)`.
     - `Box` height 108, shape 18.dp, clip: `RouteMapArt(Compact)`; overlay top-start (12,10) `pickupLabel` `labelStrong` `onInk` (11sp); bottom-end (12,10) "$dropOffLabel · $arriveTime".
     - Row: `OmwAvatar(driverInitials, 40.dp, Lime)` + 10.dp + column [`driverLine` ("Hamza R. is driving") `bodyStrong` `onInk`; `carLine` `label` `onInkMuted`] + weight + `AvatarStack(riders, 30.dp, ringColor = inkRaised)`.
     - Two equal buttons, gap 10: `OmwButton("Message", OnDarkOutline, leadingIcon = Chats)` → `MessageDriverClicked`; `OmwButton(if (arrivedSent) "Driver notified" else "I'm at pickup", Accent)` — when `arrivedSent` the button switches to container `inkLine`, content `lime`.
   - **Empty hero** when `todayRide == null`: `DarkCard` padding 16, gap 12: overline "TODAY'S RIDE"; `titleM` `onInk` "No ride planned for today"; `body` `onInkMuted` "Find people on your route, or post your own commute."; two buttons: `OmwButton("Find a ride", Accent)` → `FindRideClicked` (TODO), `OmwButton("Post your route", OnDarkOutline)` → `PostRouteClicked`.
2. **This week** (only if `week` not empty): padding 20 h, top 18; "This week" `labelStrong` `textMuted` (13sp); 10.dp; `WeekStrip(week)`.
3. **More on your route**: padding 20 h, top 20, gap 10.
   - `SectionHeader("More on your route")` with action: small ink pill button height 36, padding 14, "Post route" `labelStrong` `onInk` with Plus icon 14.dp `lime` → `PostRouteClicked`.
   - Rows: `OmwCard(shape = card, padding 12×14, onClick = NearbyPostClicked)` → row: avatar 44 (Lime if offer, Violet if request) + 12.dp + column [title `bodyStrong`; 3.dp; subtitle `label` `textMuted`] + `OfferPill()`/`RequestPill()`.
   - Empty (`nearby` empty): `OmwCard` with `body` `textMuted`: "No one on your route yet. Post your commute so others can find you."

**Fixtures** (preview only):
- dateLabel "Thursday, 4 December", greetingName "Ammad", unread true.
- todayRide: leave "8:05", in "in 14 min", pickup "Jinnah Garden gate", drop-off "Blue Area", arrive "8:50", driver "HR", "Hamza R. is driving", "White Suzuki Cultus", riders [("FN", Violet), ("You", White)], roomId "room-hamza".
- week: Mon Done "Done", Tue Done "Done", Wed Done "Done", Thu Today "Today", Fri Upcoming "8:05".
- nearby: ("post-usman","UT", offer, "Usman T. · offering 1 seat", "Naval Anchorage → Blue Area · 8:10"), ("post-sana","SM", request, "Sana M. · needs 1 seat", "Jinnah Garden → Jinnah Ave · 8:15").
- Previews: Filled, Empty (initial state with dateLabel), Arrived (filled + `arrivedSent = true`).

### 5.4 Post detail — `feature/post_detail` (`PostDetailScreen`, `PostDetailViewModel(postId)`)

```kotlin
data class PostDetailUiState(
    val isLoading: Boolean = true,
    val post: PostDetailUi? = null,
    val requestSent: Boolean = false,
    val notFound: Boolean = false,
)
data class PostDetailUi(val isOffer: Boolean, val badgeText: String, val title: String,
    val leaveTime: String, val arriveTime: String, val seatsText: String,
    val ownerInitials: String, val ownerName: String, val ownerLine: String,
    val badges: List<String>, val features: List<String>,
    val rows: List<Pair<String, String>>, val privacyText: String, val ownerFirstName: String)
```
Intents: `BackClicked`, `MessageClicked`, `RequestSeatClicked`, `CancelRequestClicked`. Effects: `Back`, `OpenChat(roomId: String)`.
`RequestSeatClicked` → `TODO(feature-seat-request)`; **no state change** in runtime. (Preview shows both CTA states via fixtures.)
Runtime initial state: `isLoading = true` → show a centred 24.dp progress indicator on `background`; the ViewModel immediately sets `isLoading = false, notFound = true` with `// TODO(feature-post-detail): load from MatchingRepository.getFeedPost(postId)` → not-found state: `ink` top bar with back button + centred `titleS` "This post isn't available" + `body` `textMuted` "It may have been paused or removed." + `OmwButton("Back to Today", Primary)`.

Layout (filled):
1. `Box` height 280 (+ status bar inset): `RouteMapArt(Full, showPickupArea = true)`; overlays: `IconCircleButton(Back, "Back", onDark = true)` at (16,16) below status bar; `OmwPill("Pickup area · approx.", Lime)` (11sp) at (start 36, top 222); "Blue Area" `labelStrong` `onInk` at (end 20, top 98).
2. Sheet: offset −28.dp, `background`, shape `sheetTop`, padding 22 top / 20 h, gap 14, scrollable, bottom padding 100:
   - Column gap 8: `OmwPill(badgeText, if (isOffer) Lime else Violet)`; title `titleM`.
   - Row of 3 `StatTile` (light), gap 8: "Leaves"/leaveTime, "Arrives"/arriveTime, "Seats left"/seatsText.
   - Owner card (`OmwCard` shape 22.dp, padding 14, gap 12): row avatar 52 Lime + 12.dp + column [ownerName `bodyStrongL`; ownerLine `label` `textMuted`]; then `FlowRow` gap 6: badges as `OmwPill(Ink)`, features as `OmwPill(Neutral)`.
   - Rows (padding 0×4, gap 10): `InfoRow` for each pair.
   - `PrivacyNote(privacyText)` (padding h 4).
3. Bottom bar (pinned, `background`, padding 12/20/24 + `navigationBars`): message square 56.dp (`surface`, shape `cardS`, Chats icon 22.dp, `contentDescription = "Message $ownerFirstName"`) + 10.dp + `OmwButton(large = true, Modifier.weight(1f))`: not sent → "Request a seat" Primary; sent → "Request sent · waiting for $ownerFirstName" Secondary.

**Fixtures**: offer, badge "Ride offer · every weekday", title "Naval Anchorage to Blue Area", "8:10", "8:55", "1 of 3", "UT", "Usman T.", "4.7 rating · 12 commutes · Honda City", badges ["CNIC verified","Licence verified"], features ["AC","No smoking"], rows [("Days","Mon–Fri"),("Return trip","Leaves Blue Area 5:45"),("Suggested fuel share","~Rs 280 / day")], privacy "Exact pickup point is shared after Usman approves your seat. Fuel share is settled between you, outside the app.", first name "Usman". Previews: Filled, RequestSent, Loading, NotFound.

### 5.5 Create post — `feature/create_post` (`CreatePostScreen`, `CreatePostViewModel`) — fully working form state

```kotlin
enum class PostKind { Offer, Request }
data class CreatePostUiState(
    val kind: PostKind = PostKind.Offer,
    val pickup: String = "",
    val dropOff: String = "",
    val leaveWindow: String = "",
    val arriveBy: String = "",
    val days: Set<DayOfWeek> = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY),
    val seatsOffered: Int = 3,
    val fuelShare: String = "",
    val seatsNeeded: Int = 1,
    val budget: String = "",
    val isPublishing: Boolean = false,
    val errors: Map<String, String> = emptyMap(),
) { val publishLabel get() = if (kind == PostKind.Offer) "Publish ride offer" else "Publish ride request" }
```
(`DayOfWeek` = `kotlinx.datetime.DayOfWeek`.)
Intents: `KindSelected(kind)`, `PickupChanged`, `DropOffChanged`, `LeaveWindowChanged`, `ArriveByChanged`, `DayToggled(day)`, `SeatsOfferedDecrement/Increment`, `FuelShareChanged`, `SeatsNeededDecrement/Increment`, `BudgetChanged`, `PublishClicked`, `CloseClicked`. Effects: `Close`, `Published`.
Reducer rules: seatsOffered clamp 1..6; seatsNeeded clamp 1..4; `DayToggled` toggles membership; `PublishClicked` validates — pickup, dropOff, leaveWindow not blank and days not empty; errors map keys `"pickup"`, `"dropOff"`, `"leaveWindow"`, `"days"` with messages "Add a pickup area", "Add a drop-off area", "Add a departure time", "Pick at least one day". If valid: `// TODO(feature-create-post): map to CommutePostDraft and call CommutePostRepository.createPost`, no state change. Editing a field removes its error.

Layout (`background`, status-bar inset, scroll, bottom padding 100):
1. Row padding 16 top / 20 h: "Post your route" `titleM` + weight + `IconCircleButton(Close, "Close", onDark = false)`.
2. Tabs, padding 14 top / 20 h, 2 equal cards gap 10, height 112, shape 22.dp, padding 14, content top-start/bottom-start (`SpaceBetween`): icon 24.dp; title `bodyStrongL` Bold 15sp; subtitle `label` α 0.75.
   - Offer card: icon Car, "I'm driving", "Offer empty seats". Selected: `ink` bg, `onInk` text, icon `lime`.
   - Request card: icon Person, "I need a ride", "Find a seat". Selected: `violet` bg, `onViolet` text, icon `violetSoft`.
   - Unselected: `surface` bg, 1.dp `line` border, `text`, icon `text`.
   - `selectable` semantics with `Role.Tab`.
3. Padding 14 top / 20 h, column gap 10:
   - Route card (`surface`, shape `card`, padding 4×16): two rows divided by 1.dp `line`: [ring 12.dp (3.dp `ink` border) + `FieldCard`-style label "Pickup area" + field] and [square 12.dp `ink` radius 3 + "Drop-off area"]. Placeholder text `textMuted`: "e.g. Jinnah Garden Phase 1" / "e.g. Blue Area, Jinnah Avenue".
   - Row 2 × `FieldCard(numeric = true)`: "Leave between" (placeholder "8:00–8:15"), "Arrive by" (placeholder "9:00").
   - Days card (`surface`, `card`, padding 12×14, gap 10): "Commute days" `fieldLabel` `textMuted` + `DayToggleRow`.
   - If Offer: row 2 equal cards gap 10: [`surface` card: "Seats to offer" label + `Stepper(seatsOffered, 1, 6)`] [`FieldCard(numeric)` "Suggested fuel share", placeholder "Rs 300 / day"].
   - If Request: [card "Seats needed" + `Stepper(seatsNeeded, 1, 4)`] [`FieldCard(numeric)` "Budget (optional)", placeholder "Rs 250–300"].
   - Errors: under the affected card, `label` in `danger`.
   - `PrivacyNote`: "Members see your area, never your address. Share the exact pickup point in chat after a seat is confirmed."
4. Pinned bottom (padding 12/20/24 + `navigationBars`, `background`): `OmwButton(publishLabel, Primary, large = true, fillMaxWidth)`; `isPublishing` → progress indicator.

Previews: Offer empty (initial), Offer filled (pickup "Jinnah Garden Phase 1", dropOff "Blue Area, Jinnah Avenue", leave "8:00–8:15", arrive "9:00", fuel "Rs 300 / day"), Request filled (budget "Rs 250–300"), Errors (initial + all four errors).

**Unit tests** (`shared/src/commonTest/kotlin/org/onmyway/project/feature/createpost/CreatePostViewModelTest.kt`): kind switch; day toggle on/off; seats clamp at 1 and 6 (offered) and 1 and 4 (needed); publish with blanks sets all four errors; editing pickup clears its error. Test only state (not effects). If `viewModelScope` needs a Main dispatcher in host tests, add `kotlinx-coroutines-test` (`org.jetbrains.kotlinx:kotlinx-coroutines-test`, `version.ref = "coroutines"`) to the catalog and `commonTest`, and use `Dispatchers.setMain(StandardTestDispatcher())` / `resetMain()`.

### 5.6 My rides — `feature/my_rides` (`MyRidesScreen`, `MyRidesViewModel`)

```kotlin
data class MyRidesUiState(
    val activeOffer: ActiveOfferUi? = null,
    val requests: List<SeatRequestUi> = emptyList(),
)
data class ActiveOfferUi(val overline: String, val title: String, val totalSeats: Int, val takenSeats: Int, val seatsLine: String)
data class SeatRequestUi(val id: String, val initials: String, val tone: AvatarTone, val title: String, val subtitle: String,
    val message: String?, val warning: String?, val canApprove: Boolean)
```
Intents: `ApproveClicked(id)`, `DeclineClicked(id)` (both `TODO(feature-seat-request): server-authoritative call`), `MessageClicked(id)`, `PostRouteClicked`. Effects: `OpenChat(roomId)`, `OpenCreatePost`.

Layout (scroll, bottom padding `bottomBarClearance`):
1. **DarkHeader** (spacing 16): "My rides" `titleL`.
   - If `activeOffer`: `DarkCard` (shape `cardL`, padding 16, gap 14): row [overline (e.g. "YOUR OFFER · MON–FRI") `onInkMuted` + weight + `OmwPill("Active", Lime)` 11sp]; title `titleXS` `onInk`; row [`SeatMeter(total, taken)` + 10.dp + `seatsLine` `body` 13sp `onInkMuted`].
   - Else: `DarkCard`: `bodyStrong` `onInk` "You're not offering a ride yet" + `label` `onInkMuted` "Post your commute and people on your route can ask for a seat." + `OmwButton("Offer seats", Accent)` → `PostRouteClicked`.
2. Section (padding 20, top 20, bottom 10): "Seat requests" `titleS` + weight + if requests not empty `OmwPill("${requests.size} new", Violet)`.
3. Cards (padding h 20, gap 12), each `OmwCard(shape = cardL, padding 14, gap 12)`:
   - Row: `OmwAvatar(initials, 48.dp, tone)` + 12.dp + column [title `bodyStrong` 15sp; subtitle `label` `textMuted`].
   - If `message`: text in quotes, `body` 13sp, line height 20, bg `background`, shape 16.dp, padding 10×12.
   - If `warning`: row `violetSoft` bg, shape 14.dp, padding 9×12, Info icon 16 `violet` + 8.dp + `body` 13sp Medium `violet`.
   - Buttons row (2 equal, gap 8): `OmwButton("Decline", Secondary)`; second = `OmwButton("Approve", Primary)` if `canApprove`, else `OmwButton("Message", Soft)`.
4. Empty requests: `OmwCard` with `body` `textMuted`: "No seat requests yet. They'll show up here."

**Fixtures**: activeOffer("YOUR OFFER · MON–FRI", "Jinnah Garden Phase 1 to Blue Area · 8:05", 3, 2, "2 riders · 1 seat open"); requests: ("req-1","SM",Violet,"Sana M. · 1 seat","CNIC verified · Mon–Thu · 12 min ago", "I work near Jinnah Avenue and can walk to the main gate by 8:00.", null, true), ("req-2","AK",Coral,"Ali K. · 2 seats","Not verified yet · Mon–Fri · 1 h ago", null, "Asks for 2 seats, you have 1 open", false). Previews: Filled, Empty.

### 5.7 Chats list — `feature/chat` (`ChatListScreen`, `ChatListViewModel`) — not in the canvas; build from components

State `rooms: List<ChatRoomRowUi>` (`roomId, initials, tone, name, contextLine, lastMessage, time, unread: Int`). DarkHeader with "Chats" `titleL` + `PrivacyNote(onDark)` "Phone numbers stay hidden. All coordination happens here." Rows: `OmwCard` padding 12×14: avatar 44 + column [name `bodyStrong`; contextLine `label` `textMuted`; lastMessage `body` 13sp maxLines 1 ellipsis] + column end [time `caption` `textMuted`; unread → `OmwPill("$unread", Lime)`]. Empty: `OmwCard` `body` `textMuted` "No conversations yet. Message a car owner or rider from their post." Intent `RoomClicked(roomId)` → effect `OpenThread(roomId)`. Fixtures: one room ("room-hamza","HR",Lime,"Hamza R.","Weekdays · Jinnah Garden to Blue Area","Fatima also rides with us from Phase 1. See you tomorrow.","9:47 PM",1).

### 5.8 Chat thread — `feature/chat` (`ChatThreadScreen`, `ChatThreadViewModel(roomId)`)

```kotlin
data class ChatThreadUiState(
    val header: ChatHeaderUi? = null,
    val items: List<ChatItemUi> = emptyList(),
    val draft: String = "",
    val quickReplies: List<String> = listOf("Running 5 min late", "At the pickup"),
)
data class ChatHeaderUi(val initials: String, val name: String, val roleLine: String, val rideTitle: String, val rideStatus: String, val postId: String)
sealed interface ChatItemUi {
    data class System(val text: String) : ChatItemUi
    data class Message(val id: String, val text: String, val mine: Boolean, val meta: String) : ChatItemUi
}
```
Intents: `BackClicked`, `ReportClicked`, `RideContextClicked`, `DraftChanged(text)`, `SendClicked`, `QuickReplyClicked(text)`. `DraftChanged` updates state; `QuickReplyClicked` sets `draft = text`; `SendClicked` → `TODO(feature-chat): enqueue via ChatRepository.sendMessage`, then clear `draft`. Effects: `Back`, `OpenPost(postId)`, `OpenReport`.

Layout (`background`, column, `imePadding()`):
1. **DarkHeader** (shape radius 28, padding 12/16/16, spacing 12):
   - Row: back `IconButton` (Back icon `onInk`, "Back") + avatar 42 Lime + 10.dp + column [name `bodyStrongL` `onInk`; roleLine `label` `onInkMuted`] + weight + `IconCircleButton(Shield, "Report or block", onDark = true)`.
   - Ride strip (clickable, `inkRaised`, 1.dp `inkLine`, shape 18.dp, padding 10×12): 10.dp `lime` dot + column [rideTitle `labelStrong` 13sp `onInk`; rideStatus `label` `onInkMuted`] + Chevron 16 `onInkMuted`.
2. Messages `LazyColumn` (weight 1, padding 16 top / 16 h, gap 10): System → `SystemPill`; Message → `MessageBubble` + `MessageMeta`. After the last item: `PrivacyNote` centred "Phone numbers stay hidden. Use the shield button to report or block."
3. Bottom (padding 10/16/22 + `navigationBars`, gap 10): `Row` of `QuickReplyChip`s (gap 8); `ChatComposer(placeholder = "Message ${firstName}…")`.
Empty (no header yet): header shows only back button; list shows `PrivacyNote` centred "Say hello to start planning your commute."

**Fixtures**: header ("HR","Hamza R.","Car owner · CNIC verified","Weekdays · Jinnah Garden to Blue Area","Seat confirmed · leaves 8:05","post-hamza"); items: System "Hamza approved your seat"; theirs "Welcome aboard! Pickup is the bus stop right outside the Jinnah Garden main gate." / "9:44 PM"; mine "Perfect, I'll be there by 8:00. Thanks Hamza!" / "9:45 PM · Seen"; theirs "Fatima also rides with us from Phase 1. See you tomorrow." / "9:47 PM". Previews: Filled, Empty.

### 5.9 Profile — `feature/profile` (`ProfileScreen`, `ProfileViewModel`)

```kotlin
data class ProfileUiState(
    val initials: String = "",
    val name: String = "",
    val subtitle: String = "",
    val stats: List<Pair<String, String>> = emptyList(),      // value to label
    val steps: List<VerificationStepUi> = emptyList(),
)
data class VerificationStepUi(val kind: StepKind, val title: String, val subtitle: String?, val status: VerificationRowStatus)
enum class StepKind { Phone, Cnic, Licence, Car }
```
Intents: `AddStepClicked(kind)` → effect `OpenVerificationCenter`; `PrivacyClicked` (TODO); `SignOutClicked` (`TODO(feature-auth)`).

Layout (scroll, bottom padding `bottomBarClearance`):
1. **DarkHeader** (top padding 24, spacing 18): row avatar 68 Lime (Sora 23sp) + 14.dp + column [name `titleM` 22sp `onInk`; subtitle `body` 13sp `onInkMuted`]. Then row of 3 `StatTile(onDark = true, big = true)` gap 8.
   - Empty (name blank): avatar shows Person icon; name "Your profile"; no stats row.
2. Trust card (`OmwCard(cardL)`, margin 18 top / 20 h, padding 16, gap 12): row "Trust & verification" `titleS` + weight + `OmwPill("$done of ${steps.size}", Lime)`; `VerificationProgress`; `PrivacyNote` "Only our review team sees your documents. Other members just see the badge."; then `VerificationRow` per step (icons: Phone→Check/Clock per status, Cnic→Clock/Check, Licence→IdCard, Car→Car).
   - Runtime default steps (not sample data — they are the product's fixed checklist): Phone "Phone number", CNIC "CNIC", Licence "Driving licence" subtitle "Needed to offer rides", Car "Your car" subtitle "Model, colour, registration" — all `Todo` until repositories exist. Put this list in `ProfileViewModel` as the initial state.
3. Row of 2 small cards (margin 12 top / 20 h, gap 10, `OmwCard` padding 14, gap 6, column): Lock icon 20 + "Privacy" `labelStrong` 13sp; SignOut icon 20 `danger` + "Sign out" `labelStrong` 13sp `danger`.

**Fixtures**: "MA", "Muhammad Ammad", "Jinnah Garden · member since Dec 2026", stats [("3","Commutes"),("5.0","Rating"),("1","Ride group")], steps Phone Done, CNIC InReview, Licence Todo, Car Todo. Previews: Filled, New member (runtime initial state).

### Verify (after each screen)
Verify commands pass. Commit after each screen: `ui: phase 5.N — <screen>`.

---

## Phase 6 — Cleanup and notes

1. Delete placeholder composables that the new screens replaced (`HomeScreen.kt`, the old `ChatListScreen.kt`, etc.) — only if nothing references them.
2. `grep -rn "Color(0x" shared/src/commonMain/kotlin/org/onmyway/project/feature` → must be empty.
3. Write `docs/decisions/ui_redesign_notes.md`: what was built, every fallback you took, every TODO tag you added (list them: `grep -rn "TODO(" shared/src/commonMain`), and known gaps (status bar on Create Post, decorative maps instead of Google Maps, no dark mode).
4. Commit `ui: phase 6 — cleanup and notes`.

## Final acceptance checklist

- [ ] All verify commands pass on the last commit; Konsist tests (rules 1–8) pass.
- [ ] Fonts render as Sora (headings) and Inter (body) in previews.
- [ ] Every screen in §5 has `UiState`, `UiIntent`, `UiEffect`, `ViewModel`, stateless `Screen`, `Route`, and ≥2 previews.
- [ ] No sample names/routes outside `presentation/preview/` packages (`grep -rn "Hamza\|Usman\|Sana" shared/src/commonMain` hits only preview files and the Welcome illustration copy).
- [ ] Floating bottom bar appears only on Today, My rides, Chats, Profile.
- [ ] `CreatePostViewModelTest` passes.
- [ ] No changes outside `OnMyWay/OnMyWay/`; nothing pushed.

## Out of scope — do not do

Repository/use-case implementations, Supabase, real sign-in, Google Maps, push notifications, dark mode, onboarding, notifications screen, verification document upload, animations beyond Compose defaults, new dependencies other than `kotlinx-coroutines-test` (only if needed in 5.5).
