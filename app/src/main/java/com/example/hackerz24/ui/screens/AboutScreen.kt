package com.example.hackerz24.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hackerz24.ui.components.HzScaffold
import com.example.hackerz24.ui.components.PageColumn

@Composable
fun AboutScreen(onMenu: () -> Unit) {
    HzScaffold(title = "حول التطبيق", onMenu = onMenu) { padding ->
        PageColumn(Modifier.padding(padding)) {
            Spacer(Modifier.height(24.dp))
            Text(
                "HACKER Z24",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "الإصدار ${com.example.hackerz24.BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
