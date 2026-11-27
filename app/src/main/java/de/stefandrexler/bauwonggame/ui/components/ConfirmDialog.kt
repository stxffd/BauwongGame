package de.stefandrexler.bauwonggame.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import de.stefandrexler.bauwonggame.ui.theme.DarkSurface
import de.stefandrexler.bauwonggame.ui.theme.ErrorRed
import de.stefandrexler.bauwonggame.ui.theme.TextMuted
import de.stefandrexler.bauwonggame.ui.theme.TextWhite

/** Roter, umrandeter Button für Lösch-Aktionen. */
@Composable
fun DeleteButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ErrorRed),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
    ) {
        Text(text = text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

/** Sicherheitsabfrage vor dem Löschen. */
@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, fontWeight = FontWeight.Bold, color = TextWhite) },
        text = { Text(text = message, color = TextMuted) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("LÖSCHEN", color = ErrorRed, fontWeight = FontWeight.Bold)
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
