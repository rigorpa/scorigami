package com.scorigami.app.ui.round

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.scorigami.app.ui.theme.CardBackground
import com.scorigami.app.ui.theme.ContentLightGrey
import com.scorigami.app.ui.theme.HoleJumpSelectedColor
import com.scorigami.app.ui.theme.scaledSp
import com.scorigami.app.ui.theme.ContentWhite
import com.scorigami.app.ui.theme.ScreenBackground
import com.scorigami.app.ui.theme.DisabledButtonGradientEnd
import com.scorigami.app.ui.theme.DisabledButtonGradientStart
import androidx.compose.ui.unit.dp
import com.scorigami.app.ui.theme.NewRoundGradientEnd
import com.scorigami.app.ui.theme.NewRoundGradientStart
import com.scorigami.app.ui.theme.NewRoundTitleColor
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scorigami.app.viewmodel.CourseViewModel
import com.scorigami.app.viewmodel.RoundViewModel
import com.scorigami.shared.db.dao.CourseWithHoles
import com.scorigami.shared.db.entity.HoleEntity
import com.scorigami.shared.db.entity.PlayerEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoundSetupScreen(
    onBack: () -> Unit,
    onRoundStarted: () -> Unit,
    roundViewModel: RoundViewModel = hiltViewModel(),
    courseViewModel: CourseViewModel = hiltViewModel()
) {
    val courses by courseViewModel.courses.collectAsStateWithLifecycle()
    val allPlayers by roundViewModel.allPlayers.collectAsStateWithLifecycle()
    val lastPlayedCourseId by roundViewModel.lastPlayedCourseId.collectAsStateWithLifecycle()
    // Selected course *name*: a course with several tee sets (e.g. Los Colomos White/Red)
    // is one entry here; the specific tee course row is chosen at Start Round
    var selectedCourseName by remember { mutableStateOf<String?>(null) }
    var teeCourse by remember { mutableStateOf<CourseWithHoles?>(null) }
    var playerNameInput by remember { mutableStateOf("") }
    val players = remember { mutableStateListOf<String>() }
    var showCoursePicker by remember { mutableStateOf(false) }
    var showGolferPicker by remember { mutableStateOf(false) }
    var showStartHolePicker by remember { mutableStateOf(false) }
    var showTeePicker by remember { mutableStateOf(false) }
    var isShuffling by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // One group per course name (its tee sets, oldest first so White precedes Red).
    // Last played course first, remainder alphabetical.
    val courseGroups = remember(courses, lastPlayedCourseId) {
        val groups = courses.groupBy { it.course.name }.values.map { tees -> tees.sortedBy { it.course.id } }
        val last = groups.find { tees -> tees.any { it.course.id == lastPlayedCourseId } }
        val rest = groups.filter { it !== last }.sortedBy { it.first().course.name }
        if (last != null) listOf(last) + rest else rest
    }

    val selectedGroup = courseGroups.find { it.first().course.name == selectedCourseName }

    LaunchedEffect(courseGroups) {
        if (selectedGroup == null && courseGroups.isNotEmpty()) {
            selectedCourseName = courseGroups.first().first().course.name
        }
    }

    var playerToDelete by remember { mutableStateOf<PlayerEntity?>(null) }

    if (playerToDelete != null) {
        val player = playerToDelete!!
        AlertDialog(
            onDismissRequest = { playerToDelete = null },
            title = { Text("Remove Player?") },
            text = { Text("Are you sure you want to remove \"${player.name}\" from history? This will hide them from suggestions, but their past rounds and scores will remain intact.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        roundViewModel.archivePlayer(player.id)
                        // Also drop them from this round — startRound would otherwise
                        // silently unarchive them again
                        players.remove(player.name)
                        playerToDelete = null
                    }
                ) {
                    Text("Remove", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { playerToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(NewRoundGradientStart, NewRoundGradientEnd)))
            ) {
                TopAppBar(
                    title = { Text("New Round") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = ContentWhite,
                        navigationIconContentColor = ContentWhite
                    )
                )
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
            ) {
                // Gradient pill matching HomeScreen's HomeActionButton style
                val startEnabled = selectedGroup != null && players.isNotEmpty()
                val startGradient = if (startEnabled) {
                    Brush.horizontalGradient(listOf(NewRoundGradientStart, NewRoundGradientEnd))
                } else {
                    Brush.horizontalGradient(listOf(DisabledButtonGradientStart, DisabledButtonGradientEnd))
                }
                Button(
                    // Ask which hole the group tees off on before creating the round
                    // Several tee sets → ask which tees first; then the starting hole
                    onClick = {
                        val group = selectedGroup
                        if (group != null) {
                            if (group.size > 1) {
                                showTeePicker = true
                            } else {
                                teeCourse = group.first()
                                showStartHolePicker = true
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(startGradient, RoundedCornerShape(percent = 50)),
                    enabled = startEnabled,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = ContentWhite,
                        disabledContainerColor = Color.Transparent,
                        disabledContentColor = ContentWhite.copy(alpha = 0.5f)
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                        disabledElevation = 0.dp
                    )
                ) {
                    Text("Start Round")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(Modifier.height(8.dp)) }

            item {
                SectionTitle("Course", NewRoundTitleColor)
                // Gradient bubble matching the Add Player field; a transparent overlay
                // intercepts the tap (a readOnly OutlinedTextField consumes clicks itself)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedGroup?.let { courseGroupLabel(it) } ?: "Choose a course",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = {
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = ContentWhite)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = sectionFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SectionCardColor, RoundedCornerShape(12.dp))
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClickLabel = "Choose a course") { showCoursePicker = true }
                    )
                }
            }

            // Players area — filled section card (matches the scorecard's card language)
            item {
                SectionCard(label = "Players", titleColor = NewRoundTitleColor) {
                    if (players.isEmpty()) {
                        Text(
                            "No players yet — add below or tap a previous golfer",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ContentLightGrey
                        )
                    } else {
                        // Shuffle sits at the top-right of the box, above the player list
                        if (players.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Shuffle",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ContentLightGrey
                                )
                                // One tap runs 4 quick shuffles (~2s) so the reorder reads
                                // as a visible randomization rather than a single snap
                                IconButton(
                                    onClick = {
                                        if (!isShuffling) {
                                            scope.launch {
                                                isShuffling = true
                                                repeat(4) { pass ->
                                                    players.shuffle()
                                                    if (pass < 3) delay(650)
                                                }
                                                isShuffling = false
                                            }
                                        }
                                    },
                                    enabled = !isShuffling
                                ) {
                                    Icon(Icons.Default.Shuffle, contentDescription = "Shuffle player order")
                                }
                            }
                        }
                        // Tee order: drag a row by its handle to reorder (disabled mid-shuffle)
                        ReorderablePlayerList(players = players, enabled = !isShuffling)
                    }
                }
            }

            // Previous golfers — a single picker bubble (styled like the Course dropdown) that
            // opens a searchable checklist sheet; keeps the screen compact however many
            // golfers have accumulated
            if (allPlayers.isNotEmpty()) {
                item {
                    SectionTitle("Previous Golfers", NewRoundTitleColor)
                    val pickedFromHistory = allPlayers.count { players.contains(it.name) }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = if (pickedFromHistory > 0) {
                                "$pickedFromHistory of ${allPlayers.size} selected"
                            } else {
                                "Choose golfers (${allPlayers.size})"
                            },
                            onValueChange = {},
                            readOnly = true,
                            leadingIcon = {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = ContentWhite)
                            },
                            trailingIcon = {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = ContentWhite)
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = sectionFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SectionCardColor, RoundedCornerShape(12.dp))
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClickLabel = "Choose previous golfers") { showGolferPicker = true }
                        )
                    }
                }
            }

            // Add Player — below the previous-golfer pills
            item {
                SectionTitle("Add Player", NewRoundTitleColor)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = playerNameInput,
                        onValueChange = { playerNameInput = it },
                        placeholder = { Text("Player name", color = ContentLightGrey) },
                        shape = RoundedCornerShape(12.dp),
                        colors = sectionFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .background(SectionCardColor, RoundedCornerShape(12.dp)),
                        singleLine = true
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            val name = playerNameInput.trim()
                            if (name.isNotEmpty() && !players.contains(name)) {
                                players.add(name)
                                playerNameInput = ""
                            }
                        },
                        enabled = playerNameInput.isNotBlank()
                    ) {
                        Icon(Icons.Default.Add, "Add player")
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    val group = selectedGroup
    if (showTeePicker && group != null) {
        TeeSetSheet(
            tees = group,
            highlightedId = group.find { it.course.id == lastPlayedCourseId }?.course?.id
                ?: group.first().course.id,
            onTeeSelected = { tee ->
                showTeePicker = false
                teeCourse = tee
                showStartHolePicker = true
            },
            onDismiss = { showTeePicker = false }
        )
    }

    val pickerCourse = teeCourse
    if (showStartHolePicker && pickerCourse != null) {
        StartHoleSheet(
            holes = pickerCourse.holes.sortedBy { it.number },
            onHoleSelected = { hole ->
                showStartHolePicker = false
                if (players.isNotEmpty()) {
                    roundViewModel.startRound(pickerCourse.course.id, players.toList(), hole)
                    onRoundStarted()
                }
            },
            onDismiss = { showStartHolePicker = false }
        )
    }

    if (showGolferPicker) {
        GolferPickerSheet(
            allPlayers = allPlayers,
            selectedNames = players,
            onToggle = { name -> if (players.contains(name)) players.remove(name) else players.add(name) },
            onAddNew = { name -> if (!players.contains(name)) players.add(name) },
            onArchive = { playerToDelete = it },
            onDismiss = { showGolferPicker = false }
        )
    }

    // Course picker — default container (surfaceContainerLow grey), matching the app's
    // other sheets (share picker, hole notes, add/remove players)
    if (showCoursePicker) {
        ModalBottomSheet(
            onDismissRequest = { showCoursePicker = false },
            containerColor = ScreenBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 32.dp)
            ) {
                Text(
                    "Choose a Course",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Normal,
                    color = ContentWhite,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                courseGroups.forEach { tees ->
                    val first = tees.first()
                    val isSelected = first.course.name == selectedCourseName
                    ListItem(
                        headlineContent = { Text(first.course.name, fontWeight = FontWeight.SemiBold) },
                        supportingContent = {
                            Text(
                                if (tees.size > 1) {
                                    "${first.course.holeCount} holes · " +
                                        tees.joinToString(" / ") { it.course.teeName ?: "Standard" } + " tees"
                                } else {
                                    "${first.course.holeCount} holes · Par ${first.holes.sumOf { it.par }}"
                                }
                            )
                        },
                        trailingContent = {
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = ContentWhite)
                            }
                        },
                        modifier = Modifier.clickable {
                            selectedCourseName = first.course.name
                            showCoursePicker = false
                        },
                        colors = ListItemDefaults.colors(
                            containerColor = Color.Transparent,
                            headlineColor = ContentWhite,
                            supportingColor = ContentLightGrey,
                            trailingIconColor = ContentWhite
                        )
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

/**
 * Searchable checklist of previous golfers. Tapping a row toggles that golfer in/out of the
 * round (changes apply live — "Done" just closes); the red × asks to archive. When the
 * search text matches nobody exactly, a row offers to add it as a new golfer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GolferPickerSheet(
    allPlayers: List<PlayerEntity>,
    selectedNames: List<String>,
    onToggle: (String) -> Unit,
    onAddNew: (String) -> Unit,
    onArchive: (PlayerEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val trimmed = query.trim()
    val filtered = remember(allPlayers, trimmed) {
        if (trimmed.isEmpty()) allPlayers
        else allPlayers.filter { it.name.contains(trimmed, ignoreCase = true) }
    }
    val exactMatch = allPlayers.any { it.name.equals(trimmed, ignoreCase = true) } ||
        selectedNames.any { it.equals(trimmed, ignoreCase = true) }
    val selectedCount = allPlayers.count { selectedNames.contains(it.name) }

    // ScreenBackground container so the SectionCardColor row bubbles stay visible
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ScreenBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Choose Golfers",
                        style = MaterialTheme.typography.titleLarge,
                        color = ContentWhite
                    )
                    Text(
                        "$selectedCount selected",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ContentLightGrey
                    )
                }
                TextButton(onClick = onDismiss) { Text("Done", color = ContentWhite) }
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search golfers", color = ContentLightGrey) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ContentLightGrey) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = ContentWhite)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = sectionFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SectionCardColor, RoundedCornerShape(12.dp))
            )

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (trimmed.isNotEmpty() && !exactMatch) {
                    item(key = "add_new") {
                        ListItem(
                            headlineContent = { Text("Add \"$trimmed\" as a new golfer") },
                            leadingContent = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onAddNew(trimmed)
                                    query = ""
                                },
                            colors = ListItemDefaults.colors(
                                containerColor = SectionCardColor,
                                headlineColor = ContentWhite,
                                leadingIconColor = ContentWhite
                            )
                        )
                    }
                }
                if (filtered.isEmpty() && trimmed.isNotEmpty() && exactMatch) {
                    item(key = "empty") {
                        Text(
                            "\"$trimmed\" is already in this round",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ContentLightGrey,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                }
                items(filtered, key = { it.id }) { player ->
                    val checked = selectedNames.contains(player.name)
                    ListItem(
                        headlineContent = { Text(player.name, fontWeight = FontWeight.SemiBold) },
                        leadingContent = {
                            // Row click handles the toggle; the checkbox is display-only
                            Checkbox(checked = checked, onCheckedChange = null)
                        },
                        trailingContent = {
                            IconButton(onClick = { onArchive(player) }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove ${player.name} from history",
                                    tint = Color.Red,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                onClickLabel = if (checked) "Remove ${player.name} from round"
                                               else "Add ${player.name} to round"
                            ) { onToggle(player.name) },
                        colors = ListItemDefaults.colors(
                            containerColor = SectionCardColor,
                            headlineColor = ContentWhite
                        )
                    )
                }
            }
        }
    }
}

/**
 * "Which hole are you starting on?" — shown when Start Round is tapped. Same 3-column grid
 * language as the scorecard's hole-jump sheet; hole 1 is highlighted as the usual choice.
 * Tapping a hole starts the round there; dismissing the sheet cancels the start.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartHoleSheet(
    holes: List<HoleEntity>,
    onHoleSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ScreenBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                "Starting Hole",
                style = MaterialTheme.typography.titleLarge,
                color = ContentWhite
            )
            Text(
                "Which hole is your group teeing off on?",
                style = MaterialTheme.typography.bodyMedium,
                color = ContentLightGrey,
                modifier = Modifier.padding(top = 2.dp, bottom = 16.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                holes.chunked(3).forEach { rowHoles ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowHoles.forEach { h ->
                            val isDefault = h.number == 1
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(60.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isDefault) HoleJumpSelectedColor else CardBackground)
                                    .clickable(onClickLabel = "Start on hole ${h.number}") {
                                        onHoleSelected(h.number)
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "${h.number}",
                                    fontWeight = if (isDefault) FontWeight.ExtraBold else FontWeight.Normal,
                                    color = ContentWhite,
                                    fontSize = 20.scaledSp
                                )
                                Text(
                                    text = "Par ${h.par}",
                                    color = ContentLightGrey,
                                    fontSize = 12.scaledSp
                                )
                            }
                        }
                        // Keep cells equal width on a short final row
                        repeat(3 - rowHoles.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** Course dropdown text: "Los Colomos (White / Red tees)" for tee sets, else "Name (Par N)". */
private fun courseGroupLabel(tees: List<CourseWithHoles>): String {
    val first = tees.first()
    return if (tees.size > 1) {
        "${first.course.name} (" + tees.joinToString(" / ") { it.course.teeName ?: "Standard" } + " tees)"
    } else {
        "${first.course.name} (Par ${first.holes.sumOf { it.par }})"
    }
}

/**
 * "Which tees?" — shown at Start Round when the chosen course has more than one tee set.
 * One bubble row per tee with its hole count and total par; [highlightedId] (the tee last
 * played, else the first) is marked. Tapping a tee moves on to the starting-hole sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeeSetSheet(
    tees: List<CourseWithHoles>,
    highlightedId: Long,
    onTeeSelected: (CourseWithHoles) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ScreenBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Choose Tees",
                style = MaterialTheme.typography.titleLarge,
                color = ContentWhite
            )
            Text(
                "Which tees is your group playing at ${tees.first().course.name}?",
                style = MaterialTheme.typography.bodyMedium,
                color = ContentLightGrey,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            tees.forEach { tee ->
                val isHighlighted = tee.course.id == highlightedId
                ListItem(
                    headlineContent = {
                        Text("${tee.course.teeName ?: "Standard"} tees", fontWeight = FontWeight.SemiBold)
                    },
                    supportingContent = {
                        Text("${tee.course.holeCount} holes · Par ${tee.holes.sumOf { it.par }}")
                    },
                    trailingContent = {
                        if (isHighlighted) {
                            Icon(Icons.Default.Check, contentDescription = "Last played", tint = ContentWhite)
                        }
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClickLabel = "Play the ${tee.course.teeName ?: "standard"} tees") {
                            onTeeSelected(tee)
                        },
                    colors = ListItemDefaults.colors(
                        containerColor = if (isHighlighted) CardBackground else SectionCardColor,
                        headlineColor = ContentWhite,
                        supportingColor = ContentLightGrey,
                        trailingIconColor = ContentWhite
                    )
                )
            }
        }
    }
}

/**
 * The round's tee order. Each row shows its position, the name, a red × to remove, and a
 * ≡ drag handle: press-and-drag the handle to move a player up or down — rows swap as the
 * dragged row passes the halfway point of its neighbour. No library: the dragged row is
 * offset with graphicsLayer and lifted with zIndex; the list itself is reordered live.
 * Dragging only starts on the handle, so the screen's LazyColumn still scrolls normally.
 * Screen readers get "Move up" / "Move down" actions instead of the drag.
 */
@Composable
private fun ReorderablePlayerList(
    players: SnapshotStateList<String>,
    enabled: Boolean
) {
    val haptics = LocalHapticFeedback.current
    var draggedName by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    // Height of one row unit (row + divider); every row is the same height
    var rowHeightPx by remember { mutableIntStateOf(0) }

    fun move(from: Int, to: Int) {
        if (from in players.indices && to in players.indices && from != to) {
            players.add(to, players.removeAt(from))
        }
    }

    Column {
        players.forEachIndexed { index, name ->
            // key(name): players are unique by name, so each row keeps its own gesture
            // state while the list reorders underneath the drag
            key(name) {
                val isDragged = name == draggedName
                Column(
                    modifier = Modifier
                        .onSizeChanged { if (!isDragged) rowHeightPx = it.height }
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragged) dragOffset else 0f
                            shadowElevation = if (isDragged) 8f else 0f
                        }
                        .background(if (isDragged) CardBackground else Color.Transparent, RoundedCornerShape(8.dp))
                        .semantics {
                            customActions = listOfNotNull(
                                if (index > 0) CustomAccessibilityAction("Move up") {
                                    move(index, index - 1); true
                                } else null,
                                if (index < players.lastIndex) CustomAccessibilityAction("Move down") {
                                    move(index, index + 1); true
                                } else null
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${index + 1}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ContentLightGrey,
                            modifier = Modifier.widthIn(min = 24.dp)
                        )
                        Text(name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        IconButton(onClick = { players.remove(name) }) {
                            Icon(Icons.Default.Close, "Remove $name", tint = MaterialTheme.colorScheme.error)
                        }
                        if (players.size > 1) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .pointerInput(enabled) {
                                        if (!enabled) return@pointerInput
                                        detectDragGestures(
                                            onDragStart = {
                                                draggedName = name
                                                dragOffset = 0f
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                dragOffset += amount.y
                                                val from = players.indexOf(name)
                                                val half = rowHeightPx / 2f
                                                if (rowHeightPx > 0) {
                                                    if (dragOffset > half && from < players.lastIndex) {
                                                        move(from, from + 1)
                                                        dragOffset -= rowHeightPx
                                                    } else if (dragOffset < -half && from > 0) {
                                                        move(from, from - 1)
                                                        dragOffset += rowHeightPx
                                                    }
                                                }
                                            },
                                            onDragEnd = { draggedName = null; dragOffset = 0f },
                                            onDragCancel = { draggedName = null; dragOffset = 0f }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.DragHandle,
                                    contentDescription = "Drag to reorder $name",
                                    tint = if (enabled) ContentLightGrey else ContentLightGrey.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                    if (index < players.lastIndex) HorizontalDivider()
                }
            }
        }
    }
}
