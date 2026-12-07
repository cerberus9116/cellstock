package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.data.model.CellPart
import com.example.data.model.PartCategory
import com.example.data.model.isLowStock
import com.example.data.model.isOutOfStock
import com.example.ui.theme.AmberLow
import com.example.ui.theme.CoralCritical
import com.example.ui.theme.EmeraldOk
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

private val ptBrLocale = Locale("pt", "BR")
private val brlFormatter: NumberFormat = NumberFormat.getCurrencyInstance(ptBrLocale)
private val dateFormatter = SimpleDateFormat("dd/MM/yyyy HH:mm", ptBrLocale)

fun formatBrl(value: Double): String = brlFormatter.format(value)

fun formatTimestamp(timestamp: Timestamp?): String {
  val date = (timestamp ?: Timestamp.now()).toDate()
  return dateFormatter.format(date)
}

fun PartCategory.icon(): ImageVector = when (this) {
  PartCategory.DISPLAY -> Icons.Filled.PhoneAndroid
  PartCategory.BATTERY -> Icons.Filled.BatteryChargingFull
  PartCategory.CHARGING_PORT -> Icons.Filled.Cable
  PartCategory.CAMERA -> Icons.Filled.CameraAlt
  PartCategory.HOUSING -> Icons.Filled.Smartphone
  PartCategory.FLEX_BOARD -> Icons.Filled.DeveloperBoard
  PartCategory.OTHER -> Icons.Filled.Build
}

@Composable
fun StockStatusBadge(
  part: CellPart,
  modifier: Modifier = Modifier,
) {
  val (label, bgColor, textColor) = when {
    part.isOutOfStock -> Triple(
      "Sem estoque",
      CoralCritical.copy(alpha = 0.16f),
      CoralCritical,
    )
    part.isLowStock -> Triple(
      "Estoque baixo",
      AmberLow.copy(alpha = 0.16f),
      AmberLow,
    )
    else -> Triple(
      "Disponível",
      EmeraldOk.copy(alpha = 0.15f),
      EmeraldOk,
    )
  }

  Surface(
    color = bgColor,
    shape = RoundedCornerShape(8.dp),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Surface(
        color = textColor,
        shape = RoundedCornerShape(50),
        modifier = Modifier.size(6.dp),
        content = {},
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = textColor,
      )
    }
  }
}

fun stockAccentColor(part: CellPart, defaultColor: Color): Color = when {
  part.isOutOfStock -> CoralCritical
  part.isLowStock -> AmberLow
  else -> defaultColor
}
