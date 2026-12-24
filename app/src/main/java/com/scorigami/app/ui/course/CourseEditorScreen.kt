package com.scorigami.app.ui.course

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scorigami.app.ui.round.SectionCardColor
import com.scorigami.app.ui.round.SectionTitle
import com.scorigami.app.ui.round.sectionFieldColors
import com.scorigami.app.ui.theme.ContentWhite
import com.scorigami.app.ui.theme.ContentLightGrey
import com.scorigami.app.ui.theme.CoursesGradientEnd
import com.scorigami.app.ui.theme.CoursesGradientStart
import com.scorigami.app.ui.theme.DisabledButtonGradientEnd
import com.scorigami.app.ui.theme.DisabledButtonGradientStart
import com.scorigami.app.viewmodel.CourseViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseEditorScreen(
    onBack: () -> Unit,
    viewModel: CourseViewModel = hiltViewModel()
) {
    val existing by viewModel.editingCourse.collectAsStateWithLifecycle()
    var initialized by remember { mutableStateOf(false) }

    var courseName by remember { mutableStateOf("") }
    var teeName by remember { mutableStateOf("") }
    var parValues by remember { mutableStateOf(List(18) { 3 }) }
    var notesValues by remember { mutableStateOf(List(18) { "" }) }
    var distanceValues by remember { mutableStateOf(List(18) { "" }) }

    LaunchedEffect(existing, viewModel.isEditing) {
        if (initialized) return@LaunchedEffect
        if (!viewModel.isEditing) {
            // New course — keep the blank defaults.
            initialized = true
        } else if (existing != null) {
            // Editing — populate from the loaded course. Wait (don't initialize)
            // while existing is still null, which means the DB load hasn't finished.
            courseName = existing!!.course.name
            teeName = existing!!.course.teeName ?: ""
            val sorted = existing!!.holes.sortedBy { it.number }
            parValues = sorted.map { it.par }
            notesValues = sorted.map { it.notes ?: "" }
            distanceValues = sorted.map { it.distanceFeet?.toString() ?: "" }
            initialized = true
        }
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(CoursesGradientStart, CoursesGradientEnd)))
            ) {
                TopAppBar(
                    title = { Text(if (existing == null) "New Course" else "Edit Course") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = ContentWhite,
                        navigationIconContentColor = ContentWhite
                    )
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(Modifier.height(8.dp))
                SectionTitle("Course Name")
                OutlinedTextField(
                    value = courseName,
                    onValueChange = { courseName = it },
                    placeholder = { Text("Course name", color = ContentLightGrey) },
                    shape = RoundedCornerShape(12.dp),
                    colors = sectionFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SectionCardColor, RoundedCornerShape(12.dp)),
                    singleLine = true
                )
            }
            item {
                // Tee set: a course with several layouts is one course entry per tee sharing
                // the same Course Name (e.g. "Los Colomos" White + Red). Round Setup then asks
                // which tees to play. Leave blank for a single-layout course.
                SectionTitle("Tee Set (optional)")
                OutlinedTextField(
                    value = teeName,
                    onValueChange = { teeName = it },
                    placeholder = { Text("e.g. White or Red — blank if only one layout", color = ContentLightGrey) },
                    shape = RoundedCornerShape(12.dp),
                    colors = sectionFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SectionCardColor, RoundedCornerShape(12.dp)),
                    singleLine = true
                )
            }
            item {
                Text("Par per Hole", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = ContentWhite)
            }
            items(parValues.size) { index ->
                HoleEditorRow(
                    holeNumber = index + 1,
                    par = parValues[index],
                    notes = notesValues[index],
                    distance = distanceValues[index],
                    canRemove = parValues.size > 1,
                    onParChange = { newPar ->
                        parValues = parValues.toMutableList().also { it[index] = newPar }
                    },
                    onNotesChange = { newNotes ->
                        notesValues = notesValues.toMutableList().also { it[index] = newNotes }
                    },
                    onDistanceChange = { newDistance ->
                        distanceValues = distanceValues.toMutableList().also { it[index] = newDistance }
                    },
                    onRemove = {
                        parValues = parValues.toMutableList().also { it.removeAt(index) }
                        notesValues = notesValues.toMutableList().also { it.removeAt(index) }
                        distanceValues = distanceValues.toMutableList().also { it.removeAt(index) }
                    }
                )
            }
            item {
                OutlinedButton(
                    onClick = {
                        parValues = parValues + 3
                        notesValues = notesValues + ""
                        distanceValues = distanceValues + ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add Hole")
                }
            }
            item {
                // Gradient pill matching Start Round / HomeActionButton, in this screen's green
                val saveEnabled = courseName.isNotBlank()
                val saveGradient = if (saveEnabled) {
                    Brush.horizontalGradient(listOf(CoursesGradientStart, CoursesGradientEnd))
                } else {
                    Brush.horizontalGradient(listOf(DisabledButtonGradientStart, DisabledButtonGradientEnd))
                }
                Button(
                    onClick = {
                        if (courseName.isNotBlank()) {
                            viewModel.saveCourse(
                                courseName,
                                teeName,
                                parValues,
                                notesValues,
                                distanceValues.map { it.toIntOrNull() }
                            )
                            onBack()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(saveGradient, RoundedCornerShape(percent = 50)),
                    enabled = saveEnabled,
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
                    Text("Save Course")
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun HoleEditorRow(
    holeNumber: Int,
    par: Int,
    notes: String,
    distance: String,
    canRemove: Boolean,
    onParChange: (Int) -> Unit,
    onNotesChange: (String) -> Unit,
    onDistanceChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Hole $holeNumber", modifier = Modifier.weight(1f), color = ContentWhite)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (par > 2) onParChange(par - 1) },
                    enabled = par > 2
                ) { Text("−", style = MaterialTheme.typography.titleLarge) }
                Text(
                    text = "Par $par",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.widthIn(min = 56.dp),
                )
                IconButton(
                    onClick = { if (par < 6) onParChange(par + 1) },
                    enabled = par < 6
                ) { Text("+", style = MaterialTheme.typography.titleLarge) }
                IconButton(onClick = onRemove, enabled = canRemove) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Remove hole",
                        tint = if (canRemove) MaterialTheme.colorScheme.error
                               else ContentLightGrey.copy(alpha = 0.3f)
                    )
                }
            }
        }
        OutlinedTextField(
            value = distance,
            onValueChange = { new -> onDistanceChange(new.filter { it.isDigit() }.take(5)) },
            placeholder = { Text("Distance ft (optional)", color = ContentLightGrey) },
            shape = RoundedCornerShape(12.dp),
            colors = sectionFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .background(SectionCardColor, RoundedCornerShape(12.dp)),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = notes,
            onValueChange = onNotesChange,
            placeholder = { Text("Hole rules / notes (optional)", color = ContentLightGrey) },
            shape = RoundedCornerShape(12.dp),
            colors = sectionFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .background(SectionCardColor, RoundedCornerShape(12.dp)),
            minLines = 2,
            maxLines = 8
        )
    }
}
