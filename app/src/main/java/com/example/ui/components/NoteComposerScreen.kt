package com.example.ui.components

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Context
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NoteEntity
import com.example.data.service.LunarAstronomyServiceProvider
import com.example.data.service.LunarPhaseReport
import com.example.utils.VoiceToTextManager
import java.text.SimpleDateFormat
import java.util.*

/**
 * Celestial preset metadata for lunar event association.
 */
data class LunarPhasePreset(
    val name: String,
    val emoji: String,
    val defaultIllumination: Double,
    val defaultEventTitle: String,
    val suggestedCreativePrompt: String
)

/**
 * Dedicated Composable UI screen for creating and editing notes.
 * Includes an interactive date selector and automatically links the note
 * to calculated lunar phase data and astronomical ephemeris in an elegant
 * CineLuna aesthetic.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteComposerScreen(
    noteToEdit: NoteEntity? = null,
    initialDateMillis: Long? = null,
    latitude: Double = 21.4225,
    longitude: Double = 39.8262,
    onSaveNoteWithLunarPhase: (
        title: String,
        content: String,
        category: String,
        isPinned: Boolean,
        lunarPhaseTimestamp: Long?,
        lunarPhaseName: String?,
        lunarPhaseEmoji: String?,
        lunarIllumination: Double?,
        lunarEventTitle: String?
    ) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Note core editing state
    var title by remember { mutableStateOf(noteToEdit?.title ?: "") }
    var contentValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = noteToEdit?.content ?: "",
                selection = TextRange((noteToEdit?.content ?: "").length)
            )
        )
    }
    val content = contentValue.text

    // Helper for applying Markdown formatting with selection awareness
    fun applyMarkdownFormat(prefix: String, suffix: String = "", placeholder: String = "") {
        val sel = contentValue.selection
        val currentText = contentValue.text
        if (sel.start != sel.end) {
            val minPos = minOf(sel.start, sel.end).coerceIn(0, currentText.length)
            val maxPos = maxOf(sel.start, sel.end).coerceIn(0, currentText.length)
            val selectedSnippet = currentText.substring(minPos, maxPos)
            val replaced = "$prefix$selectedSnippet$suffix"
            val newText = currentText.replaceRange(minPos, maxPos, replaced)
            val newSelStart = minPos + prefix.length
            val newSelEnd = newSelStart + selectedSnippet.length
            contentValue = TextFieldValue(
                text = newText,
                selection = TextRange(newSelStart, newSelEnd)
            )
        } else {
            val insertPos = sel.start.coerceIn(0, currentText.length)
            val insertion = if (placeholder.isNotEmpty()) "$prefix$placeholder$suffix" else "$prefix$suffix"
            val newText = StringBuilder(currentText).insert(insertPos, insertion).toString()
            val newCursor = if (placeholder.isNotEmpty()) insertPos + prefix.length else insertPos + insertion.length
            val newEnd = if (placeholder.isNotEmpty()) newCursor + placeholder.length else newCursor
            contentValue = TextFieldValue(
                text = newText,
                selection = TextRange(newCursor, newEnd)
            )
        }
    }

    var selectedCategory by remember { mutableStateOf(noteToEdit?.category ?: "General") }
    var customCategoryInput by remember { mutableStateOf("") }
    var showCustomCategoryField by remember { mutableStateOf(false) }
    var isPinned by remember { mutableStateOf(noteToEdit?.isPinned ?: false) }

    // --- Date Selector & Automatic Lunar Phase Calculation State ---
    var selectedDateMillis by remember {
        mutableLongStateOf(
            noteToEdit?.lunarPhaseTimestamp
                ?: noteToEdit?.timestamp
                ?: initialDateMillis
                ?: System.currentTimeMillis()
        )
    }

    // Master toggle for linking to lunar phase data (defaults to true)
    var linkLunarEvent by remember {
        mutableStateOf(noteToEdit?.lunarPhaseTimestamp != null || noteToEdit == null || noteToEdit.lunarPhaseName != null)
    }

    // Automatically calculate lunar phase whenever selectedDateMillis, latitude or longitude change
    val calculatedLunarReport by remember(selectedDateMillis, latitude, longitude) {
        derivedStateOf {
            LunarAstronomyServiceProvider.getService().calculateLunarPhase(
                latitude = latitude,
                longitude = longitude,
                timestampMillis = selectedDateMillis
            )
        }
    }

    // Manual customization overrides
    var isManualOverrideActive by remember { mutableStateOf(false) }
    var customPhaseName by remember { mutableStateOf(noteToEdit?.lunarPhaseName ?: "") }
    var customPhaseEmoji by remember { mutableStateOf(noteToEdit?.lunarPhaseEmoji ?: "") }
    var customIllumination by remember { mutableStateOf(noteToEdit?.lunarIllumination ?: 100.0) }
    var lunarEventTitleInput by remember { mutableStateOf(noteToEdit?.lunarEventTitle ?: "") }
    var showCalendarExportDialog by remember { mutableStateOf(false) }
    var markdownMode by remember { mutableIntStateOf(0) } // 0: Edit, 1: Live Split, 2: Preview
    var showMarkdownCheatsheet by remember { mutableStateOf(false) }

    // Resolved active lunar phase parameters based on calculation or override
    val activeLunarPhase = if (isManualOverrideActive && customPhaseName.isNotBlank()) customPhaseName else calculatedLunarReport.phaseName
    val activeLunarEmoji = if (isManualOverrideActive && customPhaseEmoji.isNotBlank()) customPhaseEmoji else calculatedLunarReport.phaseEmoji
    val activeLunarIllumination = if (isManualOverrideActive) customIllumination else calculatedLunarReport.illuminationPercentage

    val activeEventTitle = remember(lunarEventTitleInput, calculatedLunarReport, isManualOverrideActive) {
        if (lunarEventTitleInput.isNotBlank()) {
            lunarEventTitleInput
        } else {
            val supermoonPrefix = if (calculatedLunarReport.isSupermoon) "Supermoon • " else ""
            "${calculatedLunarReport.phaseName} • $supermoonPrefix${calculatedLunarReport.zodiacSign}"
        }
    }

    val lunarPresets = remember {
        listOf(
            LunarPhasePreset("New Moon", "🌑", 0.0, "Astronomical Conjunction", "Intentions, dark sky observing & deep cosmos contemplation"),
            LunarPhasePreset("Young Crescent", "🌒", 4.5, "Hilal Sighting Window", "Sunset horizon scan, Danjon limit checks, twilight colors"),
            LunarPhasePreset("First Quarter", "🌓", 50.0, "Lunar Terminator Detail", "Crater shadow photography (Tycho, Copernicus, Clavius)"),
            LunarPhasePreset("Full Moon", "🌕", 100.0, "Perigee Supermoon", "Nocturnal lighting, landscape silhouettes, poetic reflection"),
            LunarPhasePreset("Waning Gibbous", "🌖", 82.0, "Late Night Moonrise", "Post-midnight illumination and quiet starfield watching"),
            LunarPhasePreset("Third Quarter", "🌗", 50.0, "Morning Terminator", "Pre-dawn high-contrast lunar surface topography"),
            LunarPhasePreset("Old Crescent", "🌘", 5.0, "Dawn Crescent Hilal", "Early morning eastern twilight crescent expedition")
        )
    }

    val defaultCategories = remember {
        listOf("General", "Observation", "Field Log", "Astrophotography", "Creative Ideas", "Research", "+ Custom")
    }

    // Voice dictation speech launcher
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!matches.isNullOrEmpty()) {
                val text = matches[0]
                if (title.isBlank()) {
                    title = text
                } else {
                    val updated = if (content.isBlank()) text else "$content $text"
                    contentValue = TextFieldValue(updated, TextRange(updated.length))
                }
                Toast.makeText(context, "Voice transcribed into note", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val wordCount = remember(content) {
        if (content.isBlank()) 0 else content.trim().split("\\s+".toRegex()).size
    }
    val characterCount = remember(content) { content.length }

    val cyanAccent = Color(0xFF38BDF8)
    val amberAccent = Color(0xFFF59E0B)
    val purpleAccent = Color(0xFFA855F7)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (noteToEdit == null) "Create Note" else "Edit Note",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = if (linkLunarEvent) {
                                "Auto-linked to $activeLunarEmoji $activeLunarPhase (${String.format(Locale.US, "%.1f%%", activeLunarIllumination)})"
                            } else {
                                "Local Room SQLite Storage"
                            },
                            fontSize = 11.sp,
                            color = if (linkLunarEvent) cyanAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("note_composer_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { isPinned = !isPinned },
                        modifier = Modifier.testTag("pin_note_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Pin Note",
                            tint = if (isPinned) amberAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = { showCalendarExportDialog = true },
                        modifier = Modifier.testTag("export_note_to_calendar_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Export to Device Calendar",
                            tint = cyanAccent
                        )
                    }

                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                Toast.makeText(context, "Please enter a note title", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            val finalCategory = if (showCustomCategoryField && customCategoryInput.isNotBlank()) {
                                customCategoryInput.trim()
                            } else {
                                selectedCategory
                            }
                            onSaveNoteWithLunarPhase(
                                title.trim(),
                                content.trim(),
                                finalCategory,
                                isPinned,
                                if (linkLunarEvent) selectedDateMillis else null,
                                if (linkLunarEvent) activeLunarPhase else null,
                                if (linkLunarEvent) activeLunarEmoji else null,
                                if (linkLunarEvent) activeLunarIllumination else null,
                                if (linkLunarEvent) activeEventTitle else null
                            )
                            Toast.makeText(context, "Note saved to CineLuna!", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = cyanAccent),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("save_note_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Black)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save", fontWeight = FontWeight.Bold, color = Color.Black)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // =========================================================================
            // SECTION 1: DATE SELECTOR & AUTOMATIC LUNAR PHASE LINKING (CineLuna Aesthetic)
            // =========================================================================
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (linkLunarEvent) cyanAccent.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Header Row with Link Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(cyanAccent.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = activeLunarEmoji,
                                    fontSize = 18.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "LUNAR PHASE & DATE SELECTOR",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = cyanAccent,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = "Automatically links note to calculated lunar phase data",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = linkLunarEvent,
                            onCheckedChange = { linkLunarEvent = it },
                            modifier = Modifier.testTag("toggle_link_lunar_event")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // ---------------------------------------------------------------------
                    // INTERACTIVE DATE SELECTOR CARD & PICKER TRIGGER
                    // ---------------------------------------------------------------------
                    val dateFormatter = remember { SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()) }
                    val formattedSelectedDate = remember(selectedDateMillis) {
                        dateFormatter.format(Date(selectedDateMillis))
                    }

                    Surface(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
                            DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    val newCal = Calendar.getInstance().apply {
                                        timeInMillis = selectedDateMillis
                                        set(Calendar.YEAR, year)
                                        set(Calendar.MONTH, month)
                                        set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                    }
                                    selectedDateMillis = newCal.timeInMillis
                                    isManualOverrideActive = false
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, cyanAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_date_picker_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = "Select Date",
                                    tint = cyanAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = formattedSelectedDate,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Tap to pick date via calendar dialog",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.EditCalendar,
                                contentDescription = null,
                                tint = cyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // ---------------------------------------------------------------------
                    // QUICK DATE NAVIGATION STEPPERS (Prev, Today, Next)
                    // ---------------------------------------------------------------------
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                selectedDateMillis -= 86_400_000L // -1 day
                                isManualOverrideActive = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("note_prev_day_btn")
                        ) {
                            Text("◀ Prev Day", fontSize = 11.sp)
                        }

                        Button(
                            onClick = {
                                selectedDateMillis = System.currentTimeMillis()
                                isManualOverrideActive = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("note_today_btn")
                        ) {
                            Text("Today", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        OutlinedButton(
                            onClick = {
                                selectedDateMillis += 86_400_000L // +1 day
                                isManualOverrideActive = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("note_next_day_btn")
                        ) {
                            Text("Next Day ▶", fontSize = 11.sp)
                        }
                    }

                    // ---------------------------------------------------------------------
                    // AUTOMATICALLY CALCULATED LUNAR PHASE CARD (Visible when linkLunarEvent is true)
                    // ---------------------------------------------------------------------
                    AnimatedVisibility(visible = linkLunarEvent) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            Spacer(modifier = Modifier.height(10.dp))

                            // CineLuna Calculated Lunar Ephemeris Display Box
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    Brush.horizontalGradient(
                                        listOf(cyanAccent.copy(alpha = 0.5f), purpleAccent.copy(alpha = 0.4f))
                                    )
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calculated_lunar_phase_card")
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = activeLunarEmoji,
                                                fontSize = 28.sp
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = activeLunarPhase,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (calculatedLunarReport.isSupermoon) {
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Surface(
                                                            color = amberAccent.copy(alpha = 0.2f),
                                                            shape = RoundedCornerShape(6.dp),
                                                            border = BorderStroke(1.dp, amberAccent.copy(alpha = 0.6f))
                                                        ) {
                                                            Text(
                                                                text = "SUPERMOON ✨",
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = amberAccent,
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = "Calculated for observer date: ${String.format(Locale.US, "%.1f%% Illum", activeLunarIllumination)}",
                                                    fontSize = 11.sp,
                                                    color = cyanAccent
                                                )
                                            }
                                        }

                                        // Status Pill
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = cyanAccent.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = if (calculatedLunarReport.isWaxing) "Waxing ↗" else "Waning ↘",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = cyanAccent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Illumination Progress Indicator
                                    LinearProgressIndicator(
                                        progress = { (activeLunarIllumination / 100.0).toFloat().coerceIn(0f, 1f) },
                                        color = cyanAccent,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Astronomical Ephemeris Details Badges
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("MOON AGE", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(
                                                    "${String.format(Locale.US, "%.1f", calculatedLunarReport.moonAgeDays)} d",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("ZODIAC", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(
                                                    calculatedLunarReport.zodiacSign,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("DISTANCE", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(
                                                    "${String.format(Locale.US, "%,.0f", calculatedLunarReport.distanceKm)} km",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Lunar Event Title Input Field
                            OutlinedTextField(
                                value = lunarEventTitleInput,
                                onValueChange = { lunarEventTitleInput = it },
                                label = { Text("Lunar Event Title (Optional)") },
                                placeholder = { Text("e.g. $activeEventTitle") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lunar_event_title_input")
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Presets for manual celestial theme selection if desired
                            Text(
                                text = "Or select celestial phase preset:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(lunarPresets) { preset ->
                                    val isSelected = activeLunarPhase == preset.name
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            isManualOverrideActive = true
                                            customPhaseName = preset.name
                                            customPhaseEmoji = preset.emoji
                                            customIllumination = preset.defaultIllumination
                                            if (lunarEventTitleInput.isBlank()) {
                                                lunarEventTitleInput = preset.defaultEventTitle
                                            }
                                        },
                                        label = {
                                            Text(
                                                "${preset.emoji} ${preset.name}",
                                                fontSize = 10.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.testTag("lunar_preset_${preset.name.lowercase().replace(' ', '_')}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // SECTION 2: CATEGORY TAGS SELECTION ROW
            // =========================================================================
            Text(
                text = "CATEGORY TAG",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = cyanAccent,
                letterSpacing = 0.8.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(defaultCategories) { cat ->
                    val isSelected = (selectedCategory == cat && !showCustomCategoryField)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (cat == "+ Custom") {
                                showCustomCategoryField = true
                            } else {
                                showCustomCategoryField = false
                                selectedCategory = cat
                            }
                        },
                        label = { Text(cat, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("category_chip_${cat.lowercase().replace(' ', '_')}")
                    )
                }
            }

            AnimatedVisibility(visible = showCustomCategoryField) {
                OutlinedTextField(
                    value = customCategoryInput,
                    onValueChange = { customCategoryInput = it },
                    label = { Text("Custom Category Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("custom_category_input")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // =========================================================================
            // SECTION 3: NOTE TITLE INPUT FIELD
            // =========================================================================
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = {
                    Text(
                        "Note Title",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                },
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                trailingIcon = {
                    IconButton(
                        onClick = {
                            try {
                                speechLauncher.launch(VoiceToTextManager.createSpeechIntent("Dictate title..."))
                            } catch (e: Exception) {
                                Toast.makeText(context, "Voice error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("dictate_title_btn")
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Dictate Title", tint = cyanAccent)
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = cyanAccent,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_composer_title_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // =========================================================================
            // SECTION 4: MULTI-LINE NOTE CONTENT INPUT & TOOLBAR
            // =========================================================================
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 260.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    // Markdown Mode Switcher & Stats Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = markdownMode == 0,
                                onClick = { markdownMode = 0 },
                                label = {
                                    Text(
                                        "Edit",
                                        fontSize = 11.sp,
                                        fontWeight = if (markdownMode == 0) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Mode",
                                        modifier = Modifier.size(13.dp)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("markdown_edit_tab_btn")
                            )

                            FilterChip(
                                selected = markdownMode == 1,
                                onClick = { markdownMode = 1 },
                                label = {
                                    Text(
                                        "Split",
                                        fontSize = 11.sp,
                                        fontWeight = if (markdownMode == 1) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.VerticalSplit,
                                        contentDescription = "Live Split Mode",
                                        modifier = Modifier.size(13.dp)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("markdown_split_tab_btn")
                            )

                            FilterChip(
                                selected = markdownMode == 2,
                                onClick = { markdownMode = 2 },
                                label = {
                                    Text(
                                        "Preview",
                                        fontSize = 11.sp,
                                        fontWeight = if (markdownMode == 2) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Visibility,
                                        contentDescription = "Markdown Preview Mode",
                                        modifier = Modifier.size(13.dp)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("markdown_preview_tab_btn")
                            )

                            IconButton(
                                onClick = { showMarkdownCheatsheet = true },
                                modifier = Modifier.size(28.dp).testTag("markdown_cheatsheet_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                    contentDescription = "Markdown Syntax Guide",
                                    tint = cyanAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Text(
                            text = "$wordCount words | $characterCount chars",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Markdown Quick Formatting Toolbar (Visible in Edit and Split modes)
                    AnimatedVisibility(visible = markdownMode != 2) {
                        Column {
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Bold Button
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable { applyMarkdownFormat("**", "**", "bold") }
                                            .testTag("format_bold_btn")
                                    ) {
                                        Text(
                                            text = "B",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // Italic Button
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable { applyMarkdownFormat("*", "*", "italic") }
                                            .testTag("format_italic_btn")
                                    ) {
                                        Text(
                                            text = "I",
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // Bold + Italic Button
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable { applyMarkdownFormat("***", "***", "bold italic") }
                                            .testTag("format_bold_italic_btn")
                                    ) {
                                        Text(
                                            text = "BI",
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // H1 Button
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable { applyMarkdownFormat("# ", "\n", "Heading 1") }
                                            .testTag("format_h1_btn")
                                    ) {
                                        Text(
                                            text = "H1",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp,
                                            color = cyanAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // H2 Button
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable { applyMarkdownFormat("## ", "\n", "Heading 2") }
                                            .testTag("format_h2_btn")
                                    ) {
                                        Text(
                                            text = "H2",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = cyanAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // H3 Button
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable { applyMarkdownFormat("### ", "\n", "Heading 3") }
                                            .testTag("format_h3_btn")
                                    ) {
                                        Text(
                                            text = "H3",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp,
                                            color = cyanAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // H4 Button
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable { applyMarkdownFormat("#### ", "\n", "Heading 4") }
                                            .testTag("format_h4_btn")
                                    ) {
                                        Text(
                                            text = "H4",
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 11.sp,
                                            color = cyanAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // Bullet list
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable { applyMarkdownFormat("- ", "", "item") }
                                            .testTag("format_bullet_btn")
                                    ) {
                                        Text(
                                            text = "• List",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // Numbered list
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable { applyMarkdownFormat("1. ", "", "item") }
                                            .testTag("format_numbered_btn")
                                    ) {
                                        Text(
                                            text = "1. Num",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // Task checklist
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable { applyMarkdownFormat("- [ ] ", "", "task") }
                                            .testTag("format_task_btn")
                                    ) {
                                        Text(
                                            text = "☑ Task",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // Blockquote
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable { applyMarkdownFormat("> ", "", "quote") }
                                            .testTag("format_quote_btn")
                                    ) {
                                        Text(
                                            text = "\" Quote",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // Inline Code
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable { applyMarkdownFormat("`", "`", "code") }
                                            .testTag("format_code_btn")
                                    ) {
                                        Text(
                                            text = "`code`",
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = purpleAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // Code Block
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable { applyMarkdownFormat("```\n", "\n```\n", "code") }
                                            .testTag("format_code_block_btn")
                                    ) {
                                        Text(
                                            text = "{ } Block",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = purpleAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // Strikethrough
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable { applyMarkdownFormat("~~", "~~", "strikethrough") }
                                            .testTag("format_strikethrough_btn")
                                    ) {
                                        Text(
                                            text = "~S~",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // Horizontal Divider
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable { applyMarkdownFormat("---\n", "") }
                                            .testTag("format_divider_btn")
                                    ) {
                                        Text(
                                            text = "— Divider",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // Timestamp
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable {
                                                val timestampStr = "\n[${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(selectedDateMillis))}] "
                                                applyMarkdownFormat(timestampStr, "")
                                            }
                                            .testTag("insert_timestamp_btn")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Schedule,
                                                contentDescription = "Insert Timestamp",
                                                tint = amberAccent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Date", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }

                                // Voice Dictation
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clickable {
                                                try {
                                                    speechLauncher.launch(VoiceToTextManager.createSpeechIntent("Dictate content..."))
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, "Voice error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                            .testTag("dictate_content_btn")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Mic,
                                                contentDescription = "Dictate Content",
                                                tint = cyanAccent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Voice", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                        modifier = Modifier.padding(vertical = 6.dp)
                    )

                    // Body: Either Editor, Live Split, or Rich Markdown Preview
                    if (markdownMode == 2) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 220.dp)
                                .padding(vertical = 4.dp),
                            color = Color.Transparent
                        ) {
                            if (content.isBlank()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EditNote,
                                        contentDescription = null,
                                        tint = cyanAccent.copy(alpha = 0.7f),
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = "Markdown Preview Mode",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Write your note with rich Markdown in the Edit tab to see live formatted headings, bold, italics, checklists, and code blocks rendered here.",
                                        fontSize = 12.sp,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        lineHeight = 16.sp
                                    )
                                }
                            } else {
                                MarkdownContentView(
                                    markdown = content,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            TextField(
                                value = contentValue,
                                onValueChange = { contentValue = it },
                                placeholder = {
                                    Text(
                                        "Start typing with rich Markdown formatting...\n\n# Header 1\n## Header 2\n**Bold text**, *Italic text*, `code`\n> Quote\n- [ ] Checklist task",
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                },
                                textStyle = LocalTextStyle.current.copy(
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp
                                ),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = if (markdownMode == 1) 140.dp else 200.dp)
                                    .testTag("note_composer_content_input")
                            )

                            // Live Split Markdown Preview
                            if (markdownMode == 1 && content.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(bottom = 6.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Visibility,
                                                contentDescription = null,
                                                tint = cyanAccent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                "Live Formatted Markdown",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = cyanAccent
                                            )
                                        }
                                        MarkdownContentView(
                                            markdown = content,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCalendarExportDialog) {
        val exportItem = remember(
            title, content, selectedDateMillis, activeLunarPhase,
            activeLunarEmoji, activeLunarIllumination, activeEventTitle, selectedCategory
        ) {
            val noteTitle = if (title.isNotBlank()) title.trim() else "Lunar Observation Note"
            val noteContent = if (content.isNotBlank()) content.trim() else "Observation and creative reflection linked to $activeLunarPhase"
            val dummyNote = NoteEntity(
                id = noteToEdit?.id ?: 0L,
                title = noteTitle,
                content = noteContent,
                category = if (showCustomCategoryField && customCategoryInput.isNotBlank()) customCategoryInput.trim() else selectedCategory,
                isPinned = isPinned,
                lunarPhaseTimestamp = if (linkLunarEvent) selectedDateMillis else null,
                lunarPhaseName = if (linkLunarEvent) activeLunarPhase else null,
                lunarPhaseEmoji = if (linkLunarEvent) activeLunarEmoji else null,
                lunarIllumination = if (linkLunarEvent) activeLunarIllumination else null,
                lunarEventTitle = if (linkLunarEvent) activeEventTitle else null,
                timestamp = selectedDateMillis
            )
            com.example.utils.LunarCalendarExportManager.createExportItemFromNote(
                note = dummyNote,
                isAllDay = false,
                reminderMinutes = 60,
                defaultLocation = "Observation Site (Lat: ${String.format(java.util.Locale.US, "%.4f", latitude)}, Lon: ${String.format(java.util.Locale.US, "%.4f", longitude)})"
            )
        }

        LunarCalendarExportDialog(
            item = exportItem,
            onDismissRequest = { showCalendarExportDialog = false },
            onExportComplete = {
                showCalendarExportDialog = false
            }
        )
    }

    if (showMarkdownCheatsheet) {
        MarkdownCheatsheetDialog(onDismiss = { showMarkdownCheatsheet = false })
    }
}

/**
 * Quick reference modal explaining supported Markdown formatting in notes.
 */
@Composable
fun MarkdownCheatsheetDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Markdown Formatting Guide",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Format your notes with rich typography using standard Markdown syntax:",
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MarkdownGuideCard("Headers & Hierarchy", "# H1 Header\n## H2 Section\n### H3 Subsection\n#### H4 Title")
                MarkdownGuideCard("Emphasis & Styling", "**Bold text** or __Bold__\n*Italic text* or _Italic_\n***Bold and italic***\n~~Strikethrough~~\n==Highlighted text==")
                MarkdownGuideCard("Lists & Checklists", "- Bullet point item\n* Alternative bullet\n1. Numbered item\n- [ ] Task checkbox\n- [x] Completed task")
                MarkdownGuideCard("Quotes & Code", "> Blockquote wisdom\n`inline code snippet`\n```kotlin\nfun lunarPhase() = 100\n```")
                MarkdownGuideCard("Dividers & Links", "---\n[Link Title](https://example.com)")
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_markdown_cheatsheet_btn")
            ) {
                Text("Got It", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun MarkdownGuideCard(title: String, sample: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(10.dp)
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = sample,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Backward compatibility overload for existing callers without date/coordinates customization.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteComposerScreen(
    noteToEdit: NoteEntity? = null,
    onSaveNote: (title: String, content: String, category: String, isPinned: Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    NoteComposerScreen(
        noteToEdit = noteToEdit,
        onSaveNoteWithLunarPhase = { title, content, category, isPinned, _, _, _, _, _ ->
            onSaveNote(title, content, category, isPinned)
        },
        onDismiss = onDismiss,
        modifier = modifier
    )
}
