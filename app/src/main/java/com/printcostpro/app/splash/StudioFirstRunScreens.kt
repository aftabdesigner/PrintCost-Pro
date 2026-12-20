package com.printcostpro.app.splash

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import com.printcostpro.core.common.firstrun.OnboardingDemo
import com.printcostpro.core.common.locale.LocaleCatalog
import com.printcostpro.core.designsystem.R
import com.printcostpro.core.designsystem.component.AssemblingPqMark
import com.printcostpro.core.designsystem.component.PrimaryAction
import com.printcostpro.core.designsystem.component.StudioDotField
import com.printcostpro.core.designsystem.component.StudioFlower
import com.printcostpro.core.designsystem.component.StudioGlobe
import com.printcostpro.core.designsystem.component.StudioRibbons
import com.printcostpro.core.designsystem.motion.pressQuoteNavigationBarsPadding
import com.printcostpro.core.designsystem.motion.pressQuoteStatusBarsPadding
import com.printcostpro.core.designsystem.motion.rememberReducedMotion
import com.printcostpro.core.designsystem.theme.AcidLime
import com.printcostpro.core.designsystem.theme.BarlowCondensed
import com.printcostpro.core.designsystem.theme.pressQuotePalette
import java.util.Locale

private val PressEase = CubicBezierEasing(0.2f, 0.8f, 0.17f, 1.08f)
private val EntryBg = Color(0xFFF5F5EF)
private val EntryInk = Color(0xFF101412)

@Composable
fun StudioSplashScreen(onContinue: (() -> Unit)? = null) {
    val reduced = rememberReducedMotion()
    val p = remember { Animatable(if (reduced) 1f else 0f) }
    val q = remember { Animatable(if (reduced) 1f else 0f) }
    val word = remember { Animatable(if (reduced) 1f else 0f) }
    val line = remember { Animatable(if (reduced) 1f else 0f) }
    val ribbons = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) {
            p.snapTo(1f); q.snapTo(1f); word.snapTo(1f); line.snapTo(1f); ribbons.snapTo(1f)
        } else {
            p.animateTo(1f, tween(740, easing = PressEase))
        }
    }
    LaunchedEffect(reduced) {
        if (!reduced) {
            kotlinx.coroutines.delay(120)
            q.animateTo(1f, tween(740, easing = CubicBezierEasing(0.2f, 0.8f, 0.17f, 1.12f)))
        }
    }
    LaunchedEffect(reduced) {
        if (!reduced) {
            kotlinx.coroutines.delay(460)
            word.animateTo(1f, tween(550))
        }
    }
    LaunchedEffect(reduced) {
        if (!reduced) line.animateTo(1f, tween(1600))
    }
    LaunchedEffect(reduced) {
        if (!reduced) ribbons.animateTo(1f, tween(2700))
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF2247F7), Color(0xFF173AF1), Color(0xFF1126AB))))
            .clickable(enabled = onContinue != null) { onContinue?.invoke() }
            .semantics { contentDescription = "PressQuote splash" },
    ) {
        val splashView = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.SideEffect {
            val activity = splashView.context as? android.app.Activity
            if (activity != null) {
                androidx.core.view.WindowCompat.getInsetsController(activity.window, splashView).isAppearanceLightStatusBars = false
            }
        }
        StudioDotField()
        StudioRibbons(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(420.dp),
            color = Color(0xFFBADAFF).copy(alpha = 0.46f),
            progress = ribbons.value,
        )
        Column(
            modifier = Modifier.align(Alignment.Center).offset(y = (-28).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AssemblingPqMark(pProgress = p.value, qProgress = q.value, modifier = Modifier.size(118.dp))
            Spacer(Modifier.height(26.dp))
            com.printcostpro.core.designsystem.component.PressQuoteWordmark(
                color = Color.White.copy(alpha = word.value),
                fontSize = 52.sp,
                modifier = Modifier.offset(y = ((1f - word.value) * 14f).dp),
            )
            Text(
                "Know your costs. Own your profit.",
                color = Color(0xFFF4F8FF).copy(alpha = word.value),
                fontSize = 15.sp,
            )
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 66.dp)
                .width(78.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Color.White.copy(alpha = 0.30f)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(line.value)
                    .height(5.dp)
                    .background(AcidLime),
            )
        }
    }
}

@Composable
fun StudioLanguageScreen(
    state: SplashUiState,
    onQuery: (String) -> Unit,
    onSelect: (String) -> Unit,
    onContinue: () -> Unit,
    firstRun: Boolean = false,
) {
    val palette = pressQuotePalette()
    val reduced = rememberReducedMotion()
    val globe = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) globe.snapTo(1f) else globe.animateTo(1f, tween(900))
    }
    val device = LocalConfiguration.current.locales[0]?.language ?: Locale.getDefault().language
    val items = LocaleCatalog.search(state.languageQuery).sortedByDescending { it.code == device }
    val bg = if (palette.bg == Color(0xFF111413) || palette.ink == Color(0xFFFAF9EF) && palette.bg != Color(0xFFF4F3EC)) {
        Color(0xFF101412)
    } else {
        EntryBg
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(bg)
            .pressQuoteStatusBarsPadding()
            .pressQuoteNavigationBarsPadding()
            .imePadding()
            .padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
            StudioGlobe(Modifier.size(width = 230.dp, height = 124.dp), spin = globe.value)
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 52.dp, top = 8.dp)
                    .rotate(-12f)
                    .size(width = 49.dp, height = 45.dp)
                    .clip(RoundedCornerShape(15.dp, 15.dp, 4.dp, 15.dp))
                    .background(AcidLime),
                contentAlignment = Alignment.Center,
            ) { Text("A", color = EntryInk, fontWeight = FontWeight.Bold, fontSize = 24.sp) }
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 58.dp, top = 48.dp)
                    .rotate(10f)
                    .size(width = 49.dp, height = 45.dp)
                    .clip(RoundedCornerShape(13.dp, 13.dp, 13.dp, 4.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) { Text("文", color = Color(0xFF193FEB), fontWeight = FontWeight.Bold, fontSize = 22.sp) }
            StudioFlower(Modifier.align(Alignment.TopEnd).padding(end = 78.dp, top = 18.dp).size(25.dp), Color(0xFFFF7846))
        }
        Text(
            LocaleCatalog.t(state.language, "Choose your language"),
            fontFamily = BarlowCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 34.sp,
            color = palette.ink,
            textAlign = TextAlign.Center,
        )
            Text(
            LocaleCatalog.t(state.language, "Some screens are available in English only."),
            color = palette.mut,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
        )
        Row(
            Modifier
                .padding(horizontal = 21.dp)
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(palette.paper)
                .border(1.dp, palette.line, RoundedCornerShape(15.dp))
                .padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Search, contentDescription = null, tint = palette.mut)
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = state.languageQuery,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = TextStyle(color = palette.ink, fontSize = 16.sp),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier.weight(1f).semantics { contentDescription = "Search languages" },
                decorationBox = { inner ->
                    if (state.languageQuery.isEmpty()) Text(LocaleCatalog.t(state.language, "Search languages"), color = palette.mut)
                    inner()
                },
            )
        }
        if (items.isEmpty()) {
            Text(LocaleCatalog.t(state.language, "Try another language name."), color = palette.mut, modifier = Modifier.padding(16.dp))
        }
        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 21.dp, vertical = 8.dp),
        ) {
            itemsIndexed(items, key = { _, locale -> locale.code }) { _, locale ->
                val selected = state.language == locale.code
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(if (selected) palette.tone else Color.Transparent)
                        .then(if (selected) Modifier.border(1.4.dp, palette.accent, RoundedCornerShape(15.dp)) else Modifier)
                        .clickable { onSelect(locale.code) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .heightIn(min = 64.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(locale.flag, fontSize = 28.sp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(locale.nativeName, color = if (selected) palette.accent else palette.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            if (locale.code == device) LocaleCatalog.t(state.language, "Device language") else locale.englishName,
                            color = palette.mut,
                            fontSize = 13.sp,
                        )
                    }
                    Box(
                        Modifier
                            .size(23.dp)
                            .clip(CircleShape)
                            .background(if (selected) palette.accent else Color.Transparent)
                            .border(1.5.dp, if (selected) palette.accent else palette.line, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
        Box(Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
            PrimaryAction(
                label = if (firstRun) LocaleCatalog.t(state.language, "Continue") else "Done",
                onClick = onContinue,
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
            )
        }
    }
}

@Composable
fun StudioOnboardingScreen(
    index: Int,
    onSkip: () -> Unit,
    onContinue: () -> Unit,
    language: String = "en",
    onBack: () -> Unit = onSkip,
    trialQty: Int = 50,
    sheetRotated: Boolean = true,
    onTrialQty: (Int) -> Unit = {},
    onSheetRotated: (Boolean) -> Unit = {},
) {
    val palette = pressQuotePalette()
    val page = index.coerceIn(0, 2)
    val art = when (page) {
        0 -> listOf(Color(0xFFDFFF4E), Color(0xFFBCED22))
        1 -> listOf(Color(0xFFAAF6DF), Color(0xFF5CDAC7))
        else -> listOf(Color(0xFFCFDEFF), Color(0xFF95AFFE))
    }
    val titles = listOf(
        LocaleCatalog.t(language, "Know your profit") to LocaleCatalog.t(language, "before you print."),
        LocaleCatalog.t(language, "Fit more designs.") to LocaleCatalog.t(language, "Waste less film."),
        LocaleCatalog.t(language, "Send a quote") to LocaleCatalog.t(language, "with confidence."),
    )
    val bodies = listOf(
        LocaleCatalog.t(language, "Each tee costs $7 and sells for $11.67. Try a different quantity to see what you earn."),
        LocaleCatalog.t(language, "A quarter turn fits one more transfer on this sheet. Compare both layouts before printing."),
        LocaleCatalog.t(language, "Your customer sees the item, quantity and price. Your costs and profit stay private."),
    )
    BackHandler(onBack = onBack)
    Column(
        Modifier
            .fillMaxSize()
            .background(if (palette.bg == Color(0xFFF4F3EC)) EntryBg else palette.bg)
            .pressQuoteNavigationBarsPadding(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .weight(0.54f)
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(Brush.linearGradient(art)),
        ) {
            StudioRibbons(color = Color.White.copy(alpha = 0.55f))
            Row(
                Modifier
                    .fillMaxWidth()
                    .pressQuoteStatusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.58f)).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = EntryInk) }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center) {
                    repeat(3) { i ->
                        Box(
                            Modifier
                                .padding(horizontal = 3.dp)
                                .height(6.dp)
                                .width(if (i == page) 32.dp else 10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (i == page) EntryInk else Color(0x35121514)),
                        )
                    }
                }
                Text(
                    LocaleCatalog.t(language, "Skip"),
                    modifier = Modifier.clickable(onClick = onSkip).padding(8.dp).heightIn(min = 48.dp),
                    color = EntryInk,
                    fontWeight = FontWeight.Bold,
                )
            }
            when (page) {
                0 -> CostingArtwork(trialQty)
                1 -> SheetArtwork(sheetRotated)
                else -> QuoteArtworkIntro(trialQty)
            }
        }
        Column(Modifier.padding(horizontal = 25.dp, vertical = 22.dp).weight(0.46f)) {
            Text(titles[page].first, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 40.sp, color = palette.ink, lineHeight = 40.sp)
            Text(titles[page].second, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 40.sp, color = Color(0xFF193FEB), lineHeight = 40.sp)
            Spacer(Modifier.height(12.dp))
            Text(bodies[page], color = palette.mut, fontSize = 15.sp, lineHeight = 22.sp)
            Spacer(Modifier.height(14.dp))
            when (page) {
                0 -> TrialTabs(
                    OnboardingDemo.QUANTITY_TIERS.map { qty -> qty to "$qty tees" },
                    trialQty,
                    onTrialQty,
                )
                1 -> Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(palette.paper).border(1.dp, palette.line, RoundedCornerShape(15.dp)).padding(4.dp),
                ) {
                    SheetTab("Original", !sheetRotated, Modifier.weight(1f)) { onSheetRotated(false) }
                    SheetTab("Rotate 90°", sheetRotated, Modifier.weight(1f)) { onSheetRotated(true) }
                }
                else -> Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.tone).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = palette.accent)
                    Spacer(Modifier.width(8.dp))
                    Text(LocaleCatalog.t(language, "Customer PDF · No internal costs"), color = palette.accent, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.weight(1f))
            PrimaryAction(
                label = if (page >= 2) LocaleCatalog.t(language, "Start pricing") else LocaleCatalog.t(language, "Continue"),
                onClick = onContinue,
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
            )
        }
    }
}

@Composable
private fun CostingArtwork(qty: Int) {
    val profit = OnboardingDemo.grossProfit(qty)
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .align(Alignment.Center)
                .size(220.dp)
                .clip(CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
        )
        Image(
            painter = painterResource(R.drawable.artwork_0),
            contentDescription = "Purple printed tee",
            modifier = Modifier.align(Alignment.Center).size(230.dp),
            contentScale = ContentScale.Fit,
        )
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 22.dp, bottom = 28.dp)
                .rotate(-5f)
                .clip(RoundedCornerShape(17.dp))
                .background(Color(0xFF101412))
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Text(
                LocaleCatalog.t(com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current, "Gross profit"),
                color = Color.White,
                fontSize = 13.sp,
            )
            Text(
                "$${"%.2f".format(java.util.Locale.US, profit)}",
                color = AcidLime,
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
            )
        }
    }
}

@Composable
private fun SheetArtwork(rotated: Boolean) {
    val slots = OnboardingDemo.sheetSlots(rotated)
    val cols = if (rotated) 3 else 4
    val rows = if (rotated) 11 else 8
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .rotate(-12f)
                .width(150.dp)
                .height(250.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color.White)
                .padding(10.dp),
        ) {
            repeat(rows) { r ->
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    repeat(cols) { c ->
                        val i = r * cols + c
                        Box(Modifier.weight(1f).padding(1.dp), contentAlignment = Alignment.Center) {
                            if (i < slots) {
                                StudioFlower(
                                    Modifier.size(12.dp),
                                    listOf(Color(0xFFFF693C), Color(0xFF1B40EC), Color(0xFF7423BD), Color(0xFFC8EF27))[i % 4],
                                )
                            }
                        }
                    }
                }
            }
        }
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 28.dp, bottom = 12.dp)
                .rotate(5f)
                .clip(RoundedCornerShape(17.dp))
                .background(Color(0xFF101412))
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Text("$slots", color = AcidLime, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 40.sp)
            Text("designs / sheet", color = Color.White, fontSize = 13.sp)
        }
    }
}

@Composable
private fun QuoteArtworkIntro(qty: Int) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .offset(y = 28.dp)
                .fillMaxWidth(0.76f)
                .height(150.dp)
                .rotate(-6f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF294DE8)),
        )
        Column(
            Modifier
                .rotate(6f)
                .fillMaxWidth(0.66f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White)
                .padding(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StudioFlower(Modifier.size(18.dp), Color(0xFF193FEB))
                    Spacer(Modifier.width(6.dp))
                    Text("Inkline Studio", fontWeight = FontWeight.Bold, color = EntryInk, fontSize = 13.sp)
                }
                Text("QUOTE", color = Color(0xFF193FEB), fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.artwork_0), contentDescription = null, modifier = Modifier.size(48.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Classic DTF tee", fontWeight = FontWeight.Bold, color = EntryInk)
                    Text("$qty × $11.67", color = Color(0xFF535958), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total", fontWeight = FontWeight.Bold, color = EntryInk)
                Text(
                    "$${"%.2f".format(OnboardingDemo.orderTotal(qty))}",
                    color = Color(0xFF193FEB),
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                )
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 36.dp, bottom = 36.dp)
                .size(57.dp)
                .rotate(-9f)
                .clip(CircleShape)
                .background(AcidLime),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Check, contentDescription = null, tint = EntryInk) }
    }
}

@Composable
private fun TrialTabs(options: List<Pair<Int, String>>, selected: Int, onSelect: (Int) -> Unit) {
    val palette = pressQuotePalette()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(palette.paper).border(1.dp, palette.line, RoundedCornerShape(15.dp)).padding(4.dp),
    ) {
        options.forEach { (qty, label) ->
            val on = qty == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (on) palette.ink else Color.Transparent)
                    .clickable { onSelect(qty) }
                    .heightIn(min = 46.dp)
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (on) palette.bg else palette.ink, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SheetTab(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val palette = pressQuotePalette()
    Box(
        modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) palette.ink else Color.Transparent)
            .clickable(onClick = onClick)
            .heightIn(min = 46.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (selected) palette.bg else palette.ink, fontWeight = FontWeight.Bold)
    }
}
