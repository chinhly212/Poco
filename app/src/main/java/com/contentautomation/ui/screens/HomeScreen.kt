package com.contentautomation.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.contentautomation.data.db.entity.PipelineJob
import com.contentautomation.ui.components.ScreenColumn
import com.contentautomation.ui.models.AppError

@Composable
fun HomeScreen(
    systemOn: Boolean,
    errors: List<AppError>,
    jobs: List<PipelineJob>,
    onToggleSystem: () -> Unit,
    onOpenWork: () -> Unit,
    onErrorAction: (AppError) -> Unit,
    onDeleteError: (String) -> Unit,
    onClearErrors: () -> Unit,
    onOpenEditor: () -> Unit
) {
    ScreenColumn {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("MUCHI STUDIO", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary)
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onOpenEditor() },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Filled.Movie, contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary)
                    Text("BIÊN TẬP VIDEO", style = MaterialTheme.typography.labelLarge)
                    Text("Trình biên tập Video", style = MaterialTheme.typography.headlineSmall)
                    Text("Biên tập video tích hợp phụ đề và thuyết minh.")
                    Button(
                        onClick = onOpenEditor,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF168FE5))
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Text("  MỞ TRÌNH BIÊN TẬP")
                    }
                }
            }
        }
    }
}
