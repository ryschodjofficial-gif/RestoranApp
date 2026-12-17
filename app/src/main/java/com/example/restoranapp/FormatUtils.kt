package com.example.restoranapp.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import java.text.NumberFormat
import java.util.Locale

fun formatRupiah(amount: Long): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("in", "ID")).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    return formatter.format(amount).replace("Rp", "Rp ")
}

@Composable
fun orderStatusColor(status: String): Color {
    return when (status.lowercase()) {
        "baru" -> MaterialTheme.colorScheme.primary
        "diproses" -> MaterialTheme.colorScheme.tertiary
        "selesai" -> Color(0xFF2E7D32)
        "dibatalkan" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.secondary
    }
}
