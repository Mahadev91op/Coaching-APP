# DevSam Academy — Permanent Design & Skill Rules (`DESIGN_RULES.md`)

> **MANDATORY BEFORE EVERY UI CHANGE:** Read this file and apply the **Meta Astryx** (`meta/astryx`) design system pillars alongside the installed Android `design-guidelines` and `image-generation` skills before designing, modifying, or generating any screen or component.

---

## 1. Skill-First Workflow (Every Turn)
1. **Design Rules First:** Evaluate `design-guidelines` and `image-generation` skills before creating any UI surface.
2. **Generate Visuals Thoughtfully:** Whenever a screen needs a hero banner, editorial backdrop, or onboarding visual, generate clean, text-free, theme-matched assets saved to `app/src/main/res/drawable/` with an `img_` prefix and load asynchronously via Coil `AsyncImage` with explicit `aspectRatio` or `size`.
3. **Zero Inline Hex Codes:** Never hardcode `Color(0x...)` or `#RRGGBB` inside UI screens/components. All colors MUST come from semantic tokens (`MaterialTheme.colorScheme.*` or `ApexTheme.colors.*` on Android; `colors.*` in `expo-modules/src/theme/tokens.ts` on Expo).
4. **Keep Android & Expo Synced:** Any palette, spacing, type-scale, or schema token change must be mirrored between Android (`Color.kt`, `Theme.kt`, `Type.kt`, `data/*`) and Expo (`expo-modules/src/theme/tokens.ts`, `expo-modules/src/types/*`).

---

## 2. Meta Astryx Semantic Token Architecture
Our theme implements Astryx's layered semantic abstraction (primitive -> semantic -> component) tuned to a **subtle warm off-white, airy, classic academic** aesthetic (not harsh glare white, not heavy beige cream):

| Semantic Role | Token (Android / Expo) | Light Value | Dark Value | Usage |
| :--- | :--- | :--- | :--- | :--- |
| Canvas Background | `background` | `#FAF8F4` | `#12110E` | Global screen scaffold & scroll backdrop |
| Soft Well / Surface | `surfaceVariant` / `tint` | `#F4F2ED` | `#24211B` | Search wells, inactive chips, locked rows |
| Card / Elevated Surface | `cardSurface` / `surface` | `#FFFFFF` | `#1B1915` | Cards, top bar, bottom bar, drawer tiles |
| Hairline Border | `border` | `#EAE7E0` | `#353027` | Soft section dividers & inner separators |
| Crisp Border | `borderStrong` | `#D9D4C9` | `#4A4338` | Card outlines, square icon buttons, inputs |
| Primary Ink | `onBackground` / `onSurface` | `#1A1815` | `#F7F3EA` | Display titles, batch names, prices, active nav |
| Secondary Ink | `slateText` | `#453E35` | `#D6CEC0` | Descriptions, subtitles, FAQ answers |
| Muted Ink | `mutedText` | `#6E655A` | `#A09686` | Dates, counts, metadata, inactive nav |
| Brand Accent | `primary` | `#4F46E5` | `#818CF8` | Primary CTAs, active tabs, focus underlines |
| Success / Live / WA | `success` | `#16A34A` | `#22C55E` | Discount pills, enrolled status, WhatsApp |
| Warning / Locked | `warning` | `#B45309` | `#F59E0B` | Locked chapters, urgency/offer badges |
| Error / Discount | `error` | `#BE123C` | `#FB7185` | Errors, destructive actions |

**Rule:** Never tint search bars or neutral chrome with AI blue/purple washes.

---

## 3. Astryx 4-Unit Spacing & Geometry Scale
- All spacing, gaps, paddings, and offsets snap strictly to multiples of **`4.dp`** (`4, 8, 12, 16, 20, 24, 32.dp`).
- Outer horizontal screen gutter: **`16.dp`** (14.dp only on dense cards if needed).
- Standard section gap: **`20.dp`**.
- Card corner radii: **`16.dp`–`18.dp`** for primary cards, **`12.dp`** for compact inputs/icon capsules, **`CircleShape` / `999.dp`** for pills and badges.
- Prefer flat crisp borders (`1.dp`–`1.2.dp`) over heavy drop shadows for locked 60fps list scrolling.

---

## 4. Typography & Hierarchy (Semantic Roles)
- Always use hardware-crisp sans-serif rendering (`FontFamily.SansSerif` on Android until true multi-weight `.ttf` families with 400/600/700/800 are bundled).
- Use `sp` units exclusively for accessibility scaling.
- **Weight discipline:**
  - `ExtraBold (800)`: Hero headlines, section titles, batch prices, active nav labels.
  - `Bold (700)`: Card titles, button labels, badges, tabs, drawer headers.
  - `SemiBold (600)`: Metadata pills, dates, secondary labels, inactive nav labels.
  - `Medium (500)` / `Normal (400)`: Concise supporting copy and subtitles.

---

## 5. Astryx Motion Tempo & Micro-Interactions
| Band | Duration / Spec | Where to Use |
| :--- | :--- | :--- |
| **Fast** | `~160–180ms` / Spring `0.975f` press scale | Button taps, Quick Grid tiles, Goal Pill, Hero dots, chips |
| **Medium** | `~280–360ms` / Spring or FastOutSlowIn | Tab transitions, section staggered reveals, bottom sheet opens |
| **Scroll GPU** | Layer-phase `graphicsLayer { translationY }` | Auto-hiding `58.dp` bottom bar (zero layout jitter!) |

- **60fps Guarantee:** Every `LazyColumn`/`LazyRow` item must provide stable `key` and `contentType`, avoid mid-list `animateContentSize()`, and decode images asynchronously.
- **Restraint:** Motion guides attention and adds tactile feedback — never distracts or stalls scrolling.

---

## 6. Screen Architecture & Anti-Clutter Rules
1. **Show Only What Matters:** Every screen keeps only high-value actions. Never duplicate full feeds from other tabs (e.g., no full Notes Store dump on Home).
2. **Consistent Chrome:** Use the unified `StylishHamburgerButton` + `SlimBottomNavigationBar` (`58.dp`, auto-hiding) + `DevSamDrawerContent` slide-out drawer across primary screens.
3. **Scroll-Away Context Bars:** Goal switcher pills scroll naturally offscreen inside the feed instead of sticking permanently like a sticker.
4. **Atmospheric Layers:** Use subtle `Canvas` geometric patterns or warm gradient washes behind heroes instead of sterile flat boxes.
5. **Strict Access & Security:** Never bypass purchase locks (`!isEnrolled`) or weaken Firestore security rules.

---

## 7. Accessibility & Insets Checklist
- [ ] `enableEdgeToEdge()` active with proper `WindowInsets.safeDrawing` / `navigationBars` padding.
- [ ] Every custom bottom bar adds `WindowInsets.navigationBars` padding, and overlaid scroll lists carry `>= 84.dp` bottom `contentPadding`.
- [ ] Every interactive element enforces a **`>= 48.dp × 48.dp`** minimum touch target (use `Modifier.minimumInteractiveComponentSize()` before `.size()`/`.clickable` on compact controls).
- [ ] Every icon/image has a meaningful `contentDescription` (or `null` when purely decorative).
- [ ] Every primary interactive element carries a `snake_case` `Modifier.testTag(...)`.
- [ ] Friendly empty states with clear icon + concise guidance when lists are empty.
