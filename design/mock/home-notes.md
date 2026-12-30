# Zelu Home: combined mock (home-mix)

File: `home-mix/index.html` (one self-contained file, about 107 KB, Google Fonts is the only external request).
60-30-10 is applied per theme. The colours are listed below, and in a comment at the top of the HTML.

## What came from where (top to bottom)

| # | Part | Source | What changed |
|---|---|---|---|
| 1 | Round eye, moon/sun switch, menu | Owner's buttons, built as in Chit Board (e) | Sticky on Home so the eye is always in reach. The eye's lid squints and a slash draws in. The switch's spot glides, the sun's rays turn in and the moon swings in. |
| 2 | Month header | Chit Board (e) layout: name and range on the left, round arrows on the right | Range reads "27 Nov – 29 Dec, day 24 of 33" (November: "…, closed"). The title slides in the direction time moves. |
| 2b | Headline sentence | Front Page (c) | "₹17,820 left to spend, and 9 days to go." Closed month: "November closed ₹3,240 under plan." Words rise into place one after another, and on a month change the old words leave upward first. Weight capped at 600 (c used 800). |
| 3 | Spend figure + chart, straight on the page | Figure from Flickbook (b), chart by theme | **No card, tile or box behind either.** Flickbook's graphite month card and Chit Board's ink tile are gone, and both charts were restyled for the plain page in light and dark. |
| 3a | Flickbook chart (default) | b `chartHTML` | Ink pace line, dashed plan line, dotted "even pace" diagonal, **no fill**. Marigold pace dot on today with a page-coloured gap and an ink ring (marigold alone is too faint on chalk), plus one ripple when it lands. New: a dashed projection from today at the last 7 days' pace, ending where it hits the plan, labelled "Runs out 26 Dec". This draws The Current's warning onto the chart. |
| 3b | Chit Board chart | e `ticksSVG` + scrub read-out | Day bars in ink. Days over the daily allowance are dark and the rest are light, so the overspend days stand out. Today's bar is yellow with an ink outline in light mode. Future days are dots, with a dashed "₹1,818 a day" guide. |
| 3c | Chart interactions | b + e | Draw-in (line stroke draws, or bars grow with a 10 ms stagger). Press and slide on either chart: Flickbook shows a hairline and a dot riding the line ("Sat 19 Dec ₹3,090 that day, ₹39,490 so far"), Chit Board brightens the bar and dims its neighbours by distance. The arrow keys do the same (the chart is a slider). |
| 4 | Pace line | The Current (a) | "At today's pace your plan runs out on Sat 26 Dec. Keep to ₹1,980 a day and it lasts." If you are under plan it says how much you finish under and what a day still fits. A closed month shows the daily average against the plan's pace. |
| 5 | Needs you today | Chit Board (e) chits | Four chits: 6 UPI payments to name, gym bill due today, ₹2,400 in from Meera K, card bill in 3 days. Acting stamps the chit (PAID / PAYBACK / INCOME / REMIND), it dips, the stub tears off, and the neighbours glide in. The next chit then gets the yellow stub and the solid button. Each action has Undo. When none are left you see "All clear for today" with a drawn tick. "Name them" opens the one-by-one naming sheet, and finishing it stamps the chit SORTED. |
| 6 | Quick add | Chit Board (e) "your usual" chips | Chai ₹30, Auto ₹140, Milk ₹62, Flowers ₹50, Paper ₹10, and "Other amount" (opens Add). A tap flashes the chip yellow, the figure counts up, the chart grows in place, the row sweeps into Today, and a toast offers Undo. |
| 7 | Accounts | Flickbook (b) wallet stack | Balances sit on the card edges. Tap to spread or stack. The content below follows with FLIP, so nothing animates height. Generic names only: "Your bank, Savings •• 0000". |
| 8 | Today's payments | New, in the Chit Board row style | Time, letter tile, merchant, category and how paid, amount. First 5 rows, then "See all". Money in is shown in green with a +. |
| 9 | Privacy line | All concepts | "Everything stays on this phone". |
| 10 | Floating bar | b/e bar, e's tab icons | Home walls rise and the roof settles. The Payments receipt prints and its lines write. The Insights slice swings into the pie. The Bills page flips and the tick draws. One 380 ms beat. The + turns into × while Add is open. The other tabs show a short "comes next" screen. |
| + | Add sheet | Chit Board (e) | Circular reveal out of the +. Spent / Received / Transfer, a keypad that adds sums (120 + 80 = ₹200), Paid by, What for, note. Save draws a tick, the sheet closes, and the payment lands in Today. The computer keyboard works too. |

Menu → **Theme**: Flickbook (default, selected) or Chit Board. Each option shows a small preview in its own colours, and the name is set in its own font. Picking one closes the menu. The whole screen then crossfades (palette and font, using View Transitions, or a colour crossfade where those aren't available), and the new chart draws itself in. The choice and light/dark are saved in localStorage inside try/catch, so blocked storage doesn't break the page.

## Theme tokens

| Token | Flickbook light | Flickbook dark | Chit Board light | Chit Board dark |
|---|---|---|---|---|
| Page (60%) | #EDEDE7 | #121311 | #EEEDE7 | #121315 |
| Cards / keys | #FFFFFF | #1C1D1A / #30312C | #F9F8F4 | #1C1D20 / #2C2E33 |
| Sheet | #EDEDE7 | #242521 | #EEEDE7 | #222428 |
| Ink (30%) | #1B1C19 | #E9E9E1 | #151618 | #ECEAE3 |
| Muted text | #585B54 / #666962 | #A6A99F / #979A91 | #55575B / #67696D | #A6A8AC / #8E9095 |
| Accent (10%) | Marigold #FFB01F | #F2B544 | Rickshaw yellow #FFC800 | #F5C84A |
| Spend figure | ink | marigold | ink | yellow |
| + button | graphite, white + | #E9E9E1, dark + | ink, yellow + | yellow, ink + |
| Warning text | #A8400D | #EE9A6C | #A3430C | #EE9A6C |
| Money in | #1E7A46 | #6CC795 | #18703F | #5BC287 |
| Font | Archivo (money 112% wide, headline 74%) | same | Anek Latin (money 112%, headline 82%) | same |

Where the accent goes: today's pace dot or bar, the top chit's stub, the quick-add flash, the Save key, the All-clear tick. In dark mode it also colours the spend figure. On chalk in light mode the accent fails text contrast (about 1.7:1), so the light-mode figure is ink.

## Numbers in the sample (they agree with each other)
- December runs 27 Nov – 29 Dec (33 days). Today is Sun 20 Dec, day 24. Plan ₹60,000, spent ₹42,180, so ₹17,820 is left with 9 days to go.
- The last 7 days ran at ₹2,970 a day, so the plan runs out on Sat 26 Dec. ₹17,820 ÷ 9 gives ₹1,980 a day. (The owner's example "₹962 a day" can't be true alongside ₹17,820 and 9 days, so the mock uses figures that add up.)
- The total spent is still below the even-pace line. That's why the chart shows the line under the diagonal while the projection turns up and crosses the plan.
- November: ₹56,760 spent, so it closed ₹3,240 under plan.
- Today's spending is ₹2,690 across 8 payments, plus ₹2,400 in.

## Compose notes
- **Themes**: one `ZeluTheme(skin, dark)` providing a `ZeluColors` data class (the token table above) and a `Typography` per skin. Archivo and Anek Latin are both variable fonts, so use `FontVariation.width()` for the wide money style and the narrow headline style. Crossfade on a skin change: `Crossfade(targetState = skin)` around the screen content, or snapshot the old frame (`GraphicsLayer.toImageBitmap()`) and fade it out. After the fade, restart the chart's `Animatable` from 0. Save the skin with DataStore.
- **Pace line chart**: a `Canvas` with a `Path` of the cumulative points. Draw-in uses `PathMeasure.getSegment(0, len * progress)`. Dashed lines use `PathEffect.dashPathEffect`. The today dot is a circle with a page-coloured stroke. The projection is straight maths on the data (last-7-day average), with no ML and no network.
- **Day bars**: a `Canvas` of rounded rects. Grow them with `scale(1f, p, pivot = bottom)` per bar, with a delay of index × 10 ms.
- **Press and slide**: `pointerInput { detectHorizontalDragGestures }` (a horizontal drag only, so the `LazyColumn` keeps vertical scrolls). Map x to a day index and drive the read-out with `derivedStateOf`. Neighbour dimming is `animateFloatAsState` per bar with delay = distance × 12 ms. Make the chart a `Modifier.semantics { progressBarRangeInfo }` slider so TalkBack can step through days.
- **Headline words**: split into words in a `FlowRow`. Each word is clipped (`Modifier.clipToBounds`) with an `Animatable` offset from 110% to 0 and a 24 ms stagger.
- **Chits**: `LazyRow` with `rememberSnapFlingBehavior`. The perforated notches are a custom `Shape` (`GenericShape` subtracting two circles). The stamp is a `Box` with scale 1.4→1 and alpha. The tear is `graphicsLayer { rotationZ; translationY; alpha }` on the stub. Neighbours glide with `Modifier.animateItem()`.
- **Wallet stack**: a `Box` with cards offset by `animateDpAsState(index * gap)`. The parent height animates through `Modifier.animateContentSize()` (this is the one place a measured size change is fine in Compose).
- **Quick-add flash**: `animateColorAsState` keyed on a tap counter. The row sweep is a `drawBehind` rect with an animated scaleX and alpha.
- **Add sheet circular reveal**: a custom sheet (`Box` + `graphicsLayer { clip = true; shape = CircleShape-sized-by-progress }`) centred on the + button's position from `onGloballyPositioned`. The stock `ModalBottomSheet` can't grow from a point.
- **Back**: one `BackHandler(enabled = …)` per layer, innermost wins: confirm → sheet (Add asks "Discard this payment?" if an amount is typed) → chart read-out → non-Home tab → past month back to the current month → "Leave Zelu?" with Stay as the primary.
- **Tricky**: the light/dark circle reveal needs an old-frame snapshot (API 33+ `GraphicsLayer`), with a crossfade fallback. Everything else is standard Compose.

## Skills applied (short)
- **ui-design-review / unslop / anti-ai-look**: one hero cluster (headline, figure, chart). No gradients or glows. Weights 600 at most. No tracked caps. Tokens for every colour. `overflow-x: clip`, instant focus rings.
- **color-60-30-10**: the accent is limited to the list above. The light-mode figure is ink because of contrast. Bars use one ink ramp (light and dark for under and over allowance).
- **spacing-8pt-grid**: 4/8/12/16/24/32/40/48 tokens. Sections are 40 apart, a header sits 12 above its content, chit padding is 16.
- **button-hierarchy**: one solid button per chit (on the top chit only, the others are tint), text buttons for the second choice, Delete-style choices in confirm sheets are quiet text.
- **dark-mode**: no pure black, surfaces get lighter as they rise (the front wallet card is the lightest), accents are desaturated, and the ring on the today dot drops in dark.
- **elevation-shadows**: three tinted levels (buttons, bar and +, sheets). Dark mode drops the shadows and uses lightness.
- **ui-motion / apple-design / design-eng-workflows**: transform and opacity only. Ease-out entries, faster exits. Sheets drag down with rubber-banding and a flick dismiss. Count-ups can be interrupted. Staggers stay under 50 ms and play on first appearance only.
- **icon-motion**: tab icons act out their meaning once per selection. The + turns into ×. The eye squints and gets slashed. The sun and moon move. Ticks draw.
- **back-navigation**: Escape is Android back, one layer per press. The discard prompt protects a typed amount.
- **design-accessibility-review**: 44–48 px targets. Hidden screens and backgrounds are `inert`. The chart is a keyboard slider with a value text. Toasts use a live region. Contrast was checked for muted and warning text in all four palettes. Reduced motion keeps fades and drops movement.
- **design-ux-copy / humanize-writing**: button labels are verbs ("Mark paid", "Name them", "Keep editing"), toasts name what happened ("Added ₹30 chai, cash"), and there are no middle-dot strings in the UI copy.

## Compromises
- Long-press + for voice entry was left out to keep the file small; tap + opens Add.
- The payment page, Payments, Insights and Bills are placeholders. Tapping a payment row shows a toast.
- No browser was available here. The script was checked with `node --check` and exercised in jsdom (quick add and Undo, masking, every chit, naming all 6, month switch, theme switch, keypad sums, discard prompt, Back order, wallet). Visual layout at 360/390/412 was checked by reasoning about widths, not by screenshots.
