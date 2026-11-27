 package de.stefandrexler.bauwonggame.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.stefandrexler.bauwonggame.model.Gender
import de.stefandrexler.bauwonggame.model.Person
import de.stefandrexler.bauwonggame.ui.components.ConfirmDeleteDialog
import de.stefandrexler.bauwonggame.ui.components.DeleteButton
import de.stefandrexler.bauwonggame.ui.theme.*

@Composable
fun PeopleScreen(
    people: List<Person>,
    onAddPerson: (String, Gender) -> Unit,
    onEditPerson: (Person, String, Gender) -> Unit,
    onDeletePerson: (Person) -> Unit,
    onMovePerson: (Int, Int) -> Unit,
    onDeleteAll: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editPerson by remember { mutableStateOf<Person?>(null) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(DarkBackground, DarkSurface)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
        ) {
            Text(
                text = "Personen",
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = NeverStart,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 80.dp, bottom = 24.dp)
            )

            if (people.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Noch keine Personen hinzugefügt. Füge die Personen am besten in der Sitzreihenfolge hinzu, damit die Reihenfolge im Spiel automatisch passt.",
                        fontSize = 18.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(people) { index, person ->
                        PersonItem(
                            person = person,
                            index = index,
                            isFirst = index == 0,
                            isLast = index == people.lastIndex,
                            onEdit = { editPerson = person },
                            onDelete = { onDeletePerson(person) },
                            onMoveUp = { onMovePerson(index, index - 1) },
                            onMoveDown = { onMovePerson(index, index + 1) }
                        )
                    }
                }

                DeleteButton(
                    text = "ALLE SPIELER LÖSCHEN",
                    onClick = { showDeleteAllDialog = true },
                    modifier = Modifier.padding(top = 16.dp)
                )
            }

            Button(
                onClick = { showAddDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp)
                    .height(64.dp)
                    .background(
                        Brush.horizontalGradient(listOf(NeverStart, NeverEnd)),
                        RoundedCornerShape(24.dp)
                    ),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                shape = RoundedCornerShape(24.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "PERSON HINZUFÜGEN",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showAddDialog) {
        PersonDialog(
            title = "Neue Person",
            initialName = "",
            initialGender = Gender.MALE,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, gender ->
                onAddPerson(name, gender)
                showAddDialog = false
            }
        )
    }

    if (showDeleteAllDialog) {
        ConfirmDeleteDialog(
            title = "Alle Spieler löschen?",
            message = "Alle ${people.size} Spieler werden aus der Liste entfernt.",
            onConfirm = {
                onDeleteAll()
                showDeleteAllDialog = false
            },
            onDismiss = { showDeleteAllDialog = false }
        )
    }

    editPerson?.let { person ->
        PersonDialog(
            title = "Person bearbeiten",
            initialName = person.name,
            initialGender = person.gender,
            onDismiss = { editPerson = null },
            onConfirm = { name, gender ->
                onEditPerson(person, name, gender)
                editPerson = null
            }
        )
    }
}

@Composable
private fun PersonItem(
    person: Person,
    index: Int,
    isFirst: Boolean,
    isLast: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DarkSurface)
            .clickable { onEdit() }
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Position number
        Text(
            text = "${index + 1}.",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            modifier = Modifier.padding(end = 12.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = person.name,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = TextWhite
            )
            Text(
                text = if (person.gender == Gender.FEMALE) "Weiblich" else "Männlich",
                fontSize = 14.sp,
                color = TextMuted
            )
        }

        Row {
            // Move up button
            IconButton(
                onClick = onMoveUp,
                enabled = !isFirst
            ) {
                Icon(
                    Icons.Default.KeyboardArrowUp,
                    contentDescription = "Nach oben",
                    tint = if (isFirst) TextMuted.copy(alpha = 0.3f) else WhoWouldStart
                )
            }

            // Move down button
            IconButton(
                onClick = onMoveDown,
                enabled = !isLast
            ) {
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = "Nach unten",
                    tint = if (isLast) TextMuted.copy(alpha = 0.3f) else WhoWouldStart
                )
            }

            IconButton(onClick = onEdit) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Bearbeiten",
                    tint = WhoWouldStart
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Löschen",
                    tint = ErrorRed
                )
            }
        }
    }
}

@Composable
private fun PersonDialog(
    title: String,
    initialName: String,
    initialGender: Gender,
    onDismiss: () -> Unit,
    onConfirm: (String, Gender) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var gender by remember { mutableStateOf(initialGender) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                color = TextWhite
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = NeverStart,
                        unfocusedBorderColor = TextMuted,
                        focusedLabelColor = NeverStart,
                        unfocusedLabelColor = TextMuted,
                        cursorColor = NeverStart
                    )
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = gender == Gender.MALE,
                        onClick = { gender = Gender.MALE },
                        label = { Text("Männlich") },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = WhoWouldStart,
                            selectedLabelColor = TextWhite
                        )
                    )
                    FilterChip(
                        selected = gender == Gender.FEMALE,
                        onClick = { gender = Gender.FEMALE },
                        label = { Text("Weiblich") },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Pink500,
                            selectedLabelColor = TextWhite
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.ifBlank { "Spieler" }, gender) }
            ) {
                Text("SPEICHERN", color = NeverStart, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ABBRECHEN", color = TextMuted)
            }
        },
        containerColor = DarkSurface
    )
}

@Preview(showBackground = true)
@Composable
fun PeopleScreenPreview() {
    BauwongGameTheme {
        PeopleScreen(
            people = listOf(
                Person("Max", Gender.MALE),
                Person("Anna", Gender.FEMALE),
                Person("Tom", Gender.MALE)
            ),
            onAddPerson = { _, _ -> },
            onEditPerson = { _, _, _ -> },
            onDeletePerson = { },
            onMovePerson = { _, _ -> },
            onDeleteAll = { }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PeopleScreenEmptyPreview() {
    BauwongGameTheme {
        PeopleScreen(
            people = emptyList(),
            onAddPerson = { _, _ -> },
            onEditPerson = { _, _, _ -> },
            onDeletePerson = { },
            onMovePerson = { _, _ -> },
            onDeleteAll = { }
        )
    }
}

