package com.darkglassd3v.tabreader.ui

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.darkglassd3v.tabreader.MainActivity
import com.darkglassd3v.tabreader.Stage
import com.darkglassd3v.tabreader.logic.Chart
import com.darkglassd3v.tabreader.logic.ChartFit
import com.darkglassd3v.tabreader.logic.ChartLine
import com.darkglassd3v.tabreader.logic.ChordPro
import com.darkglassd3v.tabreader.logic.Command
import com.darkglassd3v.tabreader.logic.LoadedLibrary
import com.darkglassd3v.tabreader.logic.PageTurn
import com.darkglassd3v.tabreader.logic.PartType
import com.darkglassd3v.tabreader.logic.PdfLayout
import com.darkglassd3v.tabreader.logic.Press
import com.darkglassd3v.tabreader.logic.Progress
import com.darkglassd3v.tabreader.logic.SectionKind
import com.darkglassd3v.tabreader.logic.SetlistEntry
import com.darkglassd3v.tabreader.logic.Step
import com.darkglassd3v.tabreader.logic.Turn
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PREFS = "viewer"
private const val PERCENT_KEY = "chartPercent."
private const val PART_KEY = "preferredPart"
private const val DEFAULT_SP = 34f
private const val MIN_SP = 18f
private const val TAB_MIN_SP = 11f
private val PDF_GAP = 8.dp

/** In proporzione ai caratteri: quella del tema è fissa e ingrandendo le righe si coprono. */
private val LINE_HEIGHT = 1.25.em
private val StartGreen = Color(0xFF4CAF50)
private val EndRed = Color(0xFFE53935)

/**
 * Il brano a tutto schermo. Avanti e indietro scorrono di quasi uno schermo (pulsanti in basso o
 * ai lati, tocco sulla metà destra o sinistra, pedale bluetooth, tasti del volume); tenendo
 * premuto si passa al brano dopo o a quello prima della scaletta.
 */
@Composable
fun ViewerScreen(
    activity: MainActivity,
    loaded: LoadedLibrary,
    entries: List<SetlistEntry>,
    startIndex: Int,
    onSong: (Int) -> Unit,
    onBack: () -> Unit,
) {
    var index by remember { mutableIntStateOf(startIndex.coerceIn(0, entries.lastIndex)) }
    val prefs = remember { activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val entry = entries[index]
    // mai fuori dalla scaletta: più colpi possono arrivare prima che lo schermo si ridisegni
    val goTo: (Int) -> Unit = { index = it.coerceIn(0, entries.lastIndex) }
    val settings = activity.input.settings
    // MIDI collegato o no; niente da dire a chi non lo usa
    val midi = when {
        activity.input.midiDevices.isNotEmpty() -> true
        settings.usesMidi -> false
        else -> null
    }

    LaunchedEffect(index) { onSong(index) }

    DisposableEffect(Unit) {
        activity.setStageMode(true)
        onDispose { activity.setStageMode(false) }
    }

    key(index) {
        var partIndex by remember { mutableIntStateOf(entry.song.partIndex(prefs.getString(PART_KEY, null))) }
        val part = entry.song.parts.getOrNull(partIndex)
        val scroll = key(partIndex) { rememberScrollState() }
        var viewport by remember { mutableIntStateOf(0) }
        // dove sta andando la pagina mentre scorre; riparte da zero cambiando parte
        var heading by remember(partIndex) { mutableStateOf<Int?>(null) }
        // le schede di un brano hanno una grandezza sola, ogni PDF la sua
        val percentKey = PERCENT_KEY + if (part?.kind == PartType.PDF) part.file else entry.song.id
        var percent by remember(partIndex) { mutableIntStateOf(prefs.getInt(percentKey, ChartFit.AUTO_PERCENT)) }
        val scope = rememberCoroutineScope()
        val haptic = LocalHapticFeedback.current
        val hasNext = index < entries.lastIndex
        val hasPrev = index > 0

        val scrollTo: (Int) -> Unit = { px ->
            if (px != heading) {
                heading = px
                scope.launch {
                    try {
                        scroll.animateScrollTo(px)
                    } finally {
                        // una pressione più nuova ha già cambiato la meta: resta la sua
                        if (heading == px) heading = null
                    }
                }
            }
        }
        val turn: (Turn, Press) -> Step = { t, press ->
            PageTurn.step(t, press, scroll.value, scroll.maxValue, viewport, hasNext, hasPrev, heading).also { step ->
                when (step) {
                    is Step.ScrollTo -> scrollTo(step.px)
                    Step.NextSong -> goTo(index + 1)
                    Step.PrevSong -> goTo(index - 1)
                    Step.Stay -> Unit
                }
                // il telefono vibra quando cambia brano: si sente anche senza guardare
                if (step == Step.NextSong || step == Step.PrevSong) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
        val currentTurn by rememberUpdatedState(turn)
        val onPercent: (Int) -> Unit = {
            percent = it
            prefs.edit().putInt(percentKey, it).apply()
        }
        // chi legge un PDF (es. «Basso») lo vuole in tutti i brani; chi torna agli accordi no
        val selectPart: (Int) -> Unit = {
            partIndex = it
            prefs.edit().putString(PART_KEY, entry.song.parts[it].run { label.takeIf { kind == PartType.PDF } }).apply()
        }
        val run: (Command) -> Unit = { command ->
            when (command) {
                Command.PAGE_NEXT -> turn(Turn.NEXT, Press.TAP)
                Command.PAGE_PREV -> turn(Turn.PREV, Press.TAP)
                Command.SONG_NEXT -> turn(Turn.NEXT, Press.HOLD)
                Command.SONG_PREV -> turn(Turn.PREV, Press.HOLD)
                Command.SONG_TOP -> scrollTo(0)
                Command.NEXT_PART -> if (entry.song.parts.isNotEmpty()) selectPart((partIndex + 1) % entry.song.parts.size)
                Command.TEXT_BIGGER -> onPercent(ChartFit.step(percent, up = true))
                Command.TEXT_SMALLER -> onPercent(ChartFit.step(percent, up = false))
            }
        }
        val currentRun by rememberUpdatedState(run)
        DisposableEffect(Unit) {
            val stage = object : Stage {
                override val songCount get() = entries.size
                override fun turn(turn: Turn, press: Press) = currentTurn(turn, press)
                override fun run(command: Command) = currentRun(command)
                override fun openSong(index: Int) = goTo(index)
            }
            activity.input.stage = stage
            // un altro brano può essersi già messo al suo posto
            onDispose { if (activity.input.stage === stage) activity.input.stage = null }
        }

        LaunchedEffect(scroll) { keepPlace(scroll) }

        val progress = PageTurn.progress(scroll.value, scroll.maxValue, viewport)
        val (page, pages) = PageTurn.pageOf(scroll.value, scroll.maxValue, viewport)
        val nextSong = if (progress == Progress.END && hasNext) entries[index + 1].song.title else null
        val prevEnabled = scroll.value > 0 || hasPrev
        val nextEnabled = progress != Progress.END || hasNext
        val chart: @Composable ColumnScope.() -> Unit = {
            if (entry.song.parts.size > 1) {
                Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    entry.song.parts.forEachIndexed { i, p ->
                        FilterChip(selected = i == partIndex, onClick = { selectPart(i) }, label = { Text(p.label, fontSize = 18.sp) })
                    }
                }
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { viewport = it.height }
                    .pointerInput(index, partIndex) {
                        fun side(x: Float) = if (x < size.width / 2f) Turn.PREV else Turn.NEXT
                        detectTapGestures(
                            onTap = { currentTurn(side(it.x), Press.TAP) },
                            onLongPress = { currentTurn(side(it.x), Press.HOLD) },
                        )
                    },
            ) {
                Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                    when {
                        part == null -> Message("Questo brano non ha ancora file.")
                        // una parte nuova parte da zero: mentre si carica non resta a schermo quella di prima
                        else -> key(partIndex) {
                            if (part.kind == PartType.CHORDPRO) ChartView(loaded.file(part), percent) else PdfPages(loaded.file(part), percent, scroll)
                        }
                    }
                }
            }
        }

        // la durata scelta per il pedale vale anche per i pulsanti e il tocco sullo schermo
        val system = LocalViewConfiguration.current
        val touch = remember(system, settings.holdMs) {
            object : ViewConfiguration by system {
                override val longPressTimeoutMillis get() = settings.holdMs.toLong()
            }
        }
        CompositionLocalProvider(LocalViewConfiguration provides touch) {
            BoxWithConstraints(
                Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.displayCutout),
            ) {
                // in orizzontale lo schermo è basso: i pulsanti vanno ai lati, alti quanto lo schermo,
                // e gli accordi tengono tutta l'altezza che resta sotto una barra in alto di una riga
                val wide = maxWidth > maxHeight
                val fontPercent = percent.takeIf { part != null }
                Column(Modifier.fillMaxSize()) {
                    Header(entry, index, entries.size, fontPercent, midi, page = if (wide) "$page/$pages" else null, onBack = onBack, onPercent = onPercent)
                    // la scheda resta sempre nello stesso punto: girando il telefono cambiano solo i
                    // pulsanti attorno, e la scheda non si ricarica né torna in cima
                    Row(
                        Modifier.weight(1f).padding(if (wide) 6.dp else 0.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (wide) 6.dp else 0.dp),
                    ) {
                        if (wide) PrevButton(prevEnabled, Modifier.width(112.dp), currentTurn)
                        Column(Modifier.weight(1f).fillMaxHeight(), content = chart)
                        if (wide) NextButton(progress, nextSong, nextEnabled, titleLines = 3, Modifier.width(144.dp), currentTurn)
                    }
                    if (!wide) {
                        Row(
                            Modifier.fillMaxWidth().height(96.dp).padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PrevButton(prevEnabled, Modifier.weight(1f), currentTurn)
                            Text("$page/$pages", Modifier.width(64.dp), color = Color.White, fontSize = 18.sp, maxLines = 1, textAlign = TextAlign.Center)
                            NextButton(progress, nextSong, nextEnabled, titleLines = 1, Modifier.weight(1.4f), currentTurn)
                        }
                    }
                }
            }
        }
    }
}

/** Quando il brano cambia altezza (A−, A+, telefono girato) in alto resta la stessa riga. */
private suspend fun keepPlace(scroll: ScrollState) {
    var last = Triple(scroll.value, scroll.maxValue, scroll.viewportSize)
    snapshotFlow { Triple(scroll.value, scroll.maxValue, scroll.viewportSize) }.collect { now ->
        val (value, max, viewport) = last
        last = now
        if (now.second == max && now.third == viewport) return@collect
        val px = PageTurn.rescale(value, max, viewport, now.second, now.third)
        if (px != now.first) {
            last = now.copy(first = px)
            scroll.scrollTo(px)
        }
    }
}

/** Titolo e artista; in orizzontale su una riga sola, con il numero di pagina. */
@Composable
private fun Header(
    entry: SetlistEntry,
    index: Int,
    count: Int,
    fontPercent: Int?,
    midi: Boolean?,
    page: String?,
    onBack: () -> Unit,
    onPercent: (Int) -> Unit,
) {
    val title = "${index + 1}/$count  ${entry.song.title}"
    val details = listOf(entry.song.artist, entry.note).filter { it.isNotEmpty() }.joinToString("  ·  ")
    Row(Modifier.fillMaxWidth().padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = "Torna alla scaletta" }) {
            Text("‹", fontSize = 32.sp, color = Color.White)
        }
        if (page == null) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (details.isNotEmpty()) Text(details, color = Amber, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    Modifier.weight(1f, fill = false),
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (details.isNotEmpty()) {
                    Text(
                        details,
                        Modifier.weight(0.6f, fill = false).padding(start = 16.dp),
                        color = Amber,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(page, Modifier.padding(horizontal = 12.dp), color = Color.White, fontSize = 18.sp, maxLines = 1)
        }
        if (midi != null) {
            Text(
                if (midi) "MIDI" else "MIDI scollegato",
                Modifier.width(if (midi) 36.dp else 64.dp),
                color = if (midi) StartGreen else EndRed,
                fontSize = 12.sp,
                lineHeight = LINE_HEIGHT,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
        if (fontPercent != null) {
            FontButton("A−", 20.sp, "Più piccolo", fontPercent, ChartFit.step(fontPercent, up = false), onPercent)
            FontButton("A+", 24.sp, "Più grande", fontPercent, ChartFit.step(fontPercent, up = true), onPercent)
        }
    }
}

/** A− o A+: un tocco cambia la grandezza di un passo, tenendo premuto torna quella automatica. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FontButton(label: String, size: TextUnit, action: String, percent: Int, next: Int, onPercent: (Int) -> Unit) {
    Box(
        Modifier
            .size(52.dp)
            .semantics { stateDescription = "$percent%" }
            .clip(RoundedCornerShape(50))
            .combinedClickable(
                role = Role.Button,
                onClickLabel = action,
                onLongClickLabel = "Grandezza automatica",
                onLongClick = { onPercent(ChartFit.AUTO_PERCENT) },
                onClick = { onPercent(next) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // grigio al limite: un altro tocco non cambia niente
        Text(label, fontSize = size, fontWeight = FontWeight.Bold, color = if (next == percent) Color.Gray else Color.White, maxLines = 1)
    }
}

@Composable
private fun PrevButton(enabled: Boolean, modifier: Modifier, onTurn: (Turn, Press) -> Step) {
    StageButton(Turn.PREV, enabled, Color(0xFF2A2A2A), Color.White, "Brano prima", null, modifier, onTurn) {
        // se lo spazio non basta (telefono piccolo, caratteri di sistema grandi) va a capo, non si taglia
        Text("◀ Indietro", fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

/**
 * Premere gira pagina; tenere premuto cambia brano. Il colore dice a che punto è il brano: verde
 * in cima, giallo mentre si suona, rosso alla fine, quando per passare al prossimo («tieni
 * premuto ▶ TITOLO») va tenuto premuto.
 */
@Composable
private fun NextButton(
    progress: Progress,
    nextSong: String?,
    enabled: Boolean,
    titleLines: Int,
    modifier: Modifier,
    onTurn: (Turn, Press) -> Step,
) {
    val (background, content, state) = when {
        nextSong != null -> Triple(EndRed, Color.White, "Fine del brano: tieni premuto")
        progress == Progress.END -> Triple(Amber, Color.Black, "Fine della scaletta")
        progress == Progress.START -> Triple(StartGreen, Color.Black, "Inizio del brano")
        else -> Triple(Amber, Color.Black, "Brano in corso")
    }
    StageButton(Turn.NEXT, enabled, background, content, "Brano dopo", state, modifier, onTurn) {
        if (nextSong == null) {
            // come «◀ Indietro»: con i caratteri di sistema grandi va a capo, non si taglia
            Text("Avanti ▶", fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("tieni premuto", fontSize = 14.sp, maxLines = 1)
                Text(
                    "▶ $nextSong",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = titleLines,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Pulsante da palco: tocco breve e tocco lungo, con la descrizione di tutti e due per TalkBack. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StageButton(
    turn: Turn,
    enabled: Boolean,
    background: Color,
    content: Color,
    holdLabel: String,
    state: String?,
    modifier: Modifier,
    onTurn: (Turn, Press) -> Step,
    label: @Composable () -> Unit,
) {
    Box(
        modifier
            .fillMaxHeight()
            .then(if (state != null) Modifier.semantics { stateDescription = state } else Modifier)
            .clip(RoundedCornerShape(50))
            .background(if (enabled) background else Color(0xFF1C1C1C))
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = if (turn == Turn.NEXT) "Pagina dopo" else "Pagina prima",
                onLongClickLabel = holdLabel,
                onLongClick = { onTurn(turn, Press.HOLD) },
                onClick = { onTurn(turn, Press.TAP) },
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides if (enabled) content else Color.Gray) { label() }
    }
}

@Composable
private fun Message(text: String) {
    Text(text, Modifier.padding(24.dp), color = Color.White, fontSize = 20.sp)
}

/**
 * Scheda accordi: con la grandezza automatica la riga più lunga sta in una riga sola finché il
 * testo resta leggibile; [percent] è la scelta fatta con A− e A+.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChartView(file: File, percent: Int) {
    val chart by produceState<Result<Chart>?>(null, file) {
        value = withContext(Dispatchers.IO) { runCatching { ChordPro.parse(file.readText()) } }
    }
    val result = chart ?: return
    val c = result.getOrElse { return Message("Scheda non leggibile: ${it.message}") }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        val available = constraints.maxWidth.toFloat()
        val gapEm = 0.7f
        val style = TextStyle(fontSize = DEFAULT_SP.sp, fontWeight = FontWeight.Bold, color = Color.White)
        val widest = remember(c, density) {
            val gap = with(density) { (DEFAULT_SP * gapEm).sp.toPx() }
            c.lines.filterIsInstance<ChartLine.Chords>().maxOfOrNull { line ->
                line.tokens.sumOf { measurer.measure(it, style).size.width } + gap * (line.tokens.size - 1)
            } ?: 0f
        }
        val automatic = ChartFit.fontSize(DEFAULT_SP, widest, available, MIN_SP)
        val sp = ChartFit.scaled(automatic, percent)
        val gapDp = with(density) { (sp * gapEm).sp.toDp() }
        // tablature: carattere a larghezza fissa, grande quanto basta perché la riga più lunga
        // stia nello schermo; sotto TAB_MIN_SP si scorre di lato invece di rimpicciolire ancora
        val tabStyle = TextStyle(fontSize = (automatic * 0.6f).sp, fontFamily = FontFamily.Monospace, color = Color.White)
        val widestTab = remember(c, automatic, density) {
            c.lines.filterIsInstance<ChartLine.Tab>().maxOfOrNull { measurer.measure(it.text, tabStyle).size.width }?.toFloat() ?: 0f
        }
        val tabSp = ChartFit.scaled(ChartFit.fontSize(automatic * 0.6f, widestTab, available, TAB_MIN_SP), percent)
        Column {
            groupTabs(c.lines).forEach { block ->
                when (block) {
                    is List<*> -> Column(Modifier.padding(vertical = 4.dp).horizontalScroll(rememberScrollState())) {
                        block.filterIsInstance<ChartLine.Tab>().forEach {
                            Text(it.text, style = tabStyle.copy(fontSize = tabSp.sp), softWrap = false, maxLines = 1)
                        }
                    }
                    is ChartLine.Section -> SectionLabel(block.text, sp)
                    is ChartLine.Chords -> FlowRow(horizontalArrangement = Arrangement.spacedBy(gapDp)) {
                        block.tokens.forEach { Text(it, style = style.copy(fontSize = sp.sp)) }
                    }
                    is ChartLine.Lyrics -> Text(block.text, color = Color(0xFFE0E0E0), fontSize = (sp * 0.75f).sp, lineHeight = LINE_HEIGHT)
                    ChartLine.Blank -> Spacer(Modifier.height((sp * 0.5f).dp))
                }
            }
            Spacer(Modifier.height(64.dp))
        }
    }
}

/** Colore per tipo di parte: lo stesso in tutti i brani, così si riconosce con la coda dell'occhio. */
private fun sectionColor(kind: SectionKind): Color? = when (kind) {
    SectionKind.INTRO -> Color(0xFF4DD0E1)
    SectionKind.VERSE -> Color(0xFF81C784)
    SectionKind.PRE_CHORUS -> Color(0xFFDCE775)
    SectionKind.CHORUS -> Color(0xFFFFC107)
    SectionKind.BRIDGE -> Color(0xFFCE93D8)
    SectionKind.RIFF -> Color(0xFFFF8A65)
    SectionKind.SOLO -> Color(0xFFF06292)
    SectionKind.BREAK -> Color(0xFF64B5F6)
    SectionKind.ENDING -> Color(0xFFE0E0E0)
    SectionKind.OTHER -> null
}

/** Parti del brano come etichette colorate con il testo nero; le note restano testo grigio. */
@Composable
private fun SectionLabel(text: String, sp: Float) {
    val color = sectionColor(SectionKind.of(text))
    if (color == null) {
        Text(text, Modifier.padding(top = (sp * 0.4f).dp), color = Color(0xFFBDBDBD), fontSize = (sp * 0.6f).sp, lineHeight = LINE_HEIGHT)
        return
    }
    Text(
        text.uppercase(),
        Modifier
            .padding(top = (sp * 0.5f).dp, bottom = (sp * 0.15f).dp)
            .background(color, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 2.dp),
        color = Color.Black,
        fontSize = (sp * 0.7f).sp,
        fontWeight = FontWeight.Black,
        lineHeight = LINE_HEIGHT,
    )
}

/** Le righe di tablatura di fila diventano un blocco solo, che scorre di lato tutto insieme. */
private fun groupTabs(lines: List<ChartLine>): List<Any> {
    val out = mutableListOf<Any>()
    lines.forEach { line ->
        val last = out.lastOrNull()
        if (line is ChartLine.Tab && last is MutableList<*>) {
            @Suppress("UNCHECKED_CAST")
            (last as MutableList<ChartLine>).add(line)
        } else {
            out += if (line is ChartLine.Tab) mutableListOf<ChartLine>(line) else line
        }
    }
    return out
}

/**
 * Pagine del PDF una sotto l'altra, senza i margini bianchi: al 100% larghe quanto lo schermo,
 * ingrandite si scorrono anche di lato.
 */
@Composable
private fun PdfPages(file: File, percent: Int, scroll: ScrollState) {
    val opened by produceState<Result<PdfDocument>?>(null, file) {
        // l'apertura non si interrompe a metà: un PDF aperto va sempre chiuso
        val result = withContext(Dispatchers.IO + NonCancellable) { runCatching { PdfDocument.open(file) } }
        value = result
        awaitDispose { result.getOrNull()?.let { Dispatchers.IO.asExecutor().execute(it::close) } }
    }
    val result = opened ?: return Message("Apro il PDF…")
    val pdf = result.getOrElse { return Message("PDF non leggibile: ${it.message}") }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val width = constraints.maxWidth * percent / ChartFit.AUTO_PERCENT
        val layout = remember(pdf, width, density) { PdfLayout(pdf.ratios, width, with(density) { PDF_GAP.roundToPx() }) }
        val visible by remember(layout) { derivedStateOf { layout.visible(scroll.value, scroll.viewportSize) } }
        Column(
            Modifier.horizontalScroll(rememberScrollState()).widthIn(min = maxWidth),
            verticalArrangement = Arrangement.spacedBy(PDF_GAP),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            layout.heights.forEachIndexed { i, height ->
                val size = with(density) { Modifier.size(width.toDp(), height.toDp()) }
                Box(size.background(Color.White)) { if (i in visible) PdfPage(pdf, i, width) }
            }
            Spacer(Modifier.height(64.dp))
        }
    }
}

@Composable
private fun PdfPage(pdf: PdfDocument, index: Int, width: Int) {
    // cambiando grandezza resta la pagina di prima, allargata, finché quella nuova è pronta
    val page by produceState<Result<ImageBitmap?>?>(null, pdf, index, width) {
        value = withContext(Dispatchers.IO) { runCatching { pdf.render(index, width) } }
    }
    val result = page ?: return
    result.exceptionOrNull()?.let {
        return Text("Pagina ${index + 1} non leggibile: ${it.message}", Modifier.padding(24.dp), color = Color.Black, fontSize = 20.sp)
    }
    result.getOrNull()?.let {
        Image(it, contentDescription = "Pagina ${index + 1}", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
    }
}
