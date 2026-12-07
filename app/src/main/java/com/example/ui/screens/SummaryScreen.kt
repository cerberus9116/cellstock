package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CellPart
import com.example.data.model.CustomBrand
import com.example.data.model.isOutOfStock
import com.example.ui.components.StockStatusBadge
import com.example.ui.components.formatBrl
import com.example.ui.components.icon
import com.example.ui.theme.AmberLow
import com.example.ui.theme.CoralCritical
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.viewmodel.CategoryBreakdown
import com.example.ui.viewmodel.InventoryMetrics
import com.google.firebase.auth.FirebaseUser

@Composable
fun SummaryScreen(
  user: FirebaseUser,
  metrics: InventoryMetrics,
  availableBrands: List<String>,
  customBrands: List<CustomBrand>,
  onAddBrandClick: () -> Unit,
  onDeleteCustomBrand: (CustomBrand) -> Unit,
  onRestockClick: (CellPart) -> Unit,
  onSignOutClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var brandPendingDeletion by remember { mutableStateOf<CustomBrand?>(null) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      AccountCard(user = user, onSignOutClick = onSignOutClick)
    }

    item {
      Text(
        text = "Visão Geral do Estoque",
        style = MaterialTheme.typography.titleLarge,
      )
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MetricTile(
            title = "Peças (SKUs)",
            value = metrics.totalSkus.toString(),
            subtitle = "${metrics.totalUnits} unidades totais",
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            title = "Reposição",
            value = "${metrics.outOfStockCount + metrics.lowStockCount}",
            subtitle = "${metrics.outOfStockCount} zeradas • ${metrics.lowStockCount} baixas",
            accent = if (metrics.outOfStockCount > 0) CoralCritical
            else if (metrics.lowStockCount > 0) AmberLow
            else EmeraldOk,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MetricTile(
            title = "Capital Investido",
            value = formatBrl(metrics.totalCostValue),
            subtitle = "Soma do custo atual",
            modifier = Modifier.weight(1f),
          )
          val potentialProfit = (metrics.totalSaleValue - metrics.totalCostValue).coerceAtLeast(0.0)
          MetricTile(
            title = "Receita Potencial",
            value = formatBrl(metrics.totalSaleValue),
            subtitle = "Margem: ${formatBrl(potentialProfit)}",
            accent = EmeraldOk,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    if (metrics.categoryBreakdown.isNotEmpty()) {
      item {
        CategoryDistributionCard(breakdowns = metrics.categoryBreakdown)
      }
    }

    item {
      BrandsManagementCard(
        availableBrands = availableBrands,
        customBrands = customBrands,
        onAddBrandClick = onAddBrandClick,
        onRequestDeleteBrand = { brandPendingDeletion = it },
      )
    }

    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = if (metrics.urgentParts.isEmpty()) Icons.Filled.CheckCircleOutline
          else Icons.Filled.WarningAmber,
          contentDescription = null,
          tint = if (metrics.urgentParts.isEmpty()) EmeraldOk else AmberLow,
        )
        Text(
          text = "Reposição Urgente (${metrics.urgentParts.size})",
          style = MaterialTheme.typography.titleLarge,
        )
      }
    }

    if (metrics.urgentParts.isEmpty()) {
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          shape = MaterialTheme.shapes.medium,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CheckCircleOutline,
              contentDescription = null,
              tint = EmeraldOk,
            )
            Text(
              text = "Todas as peças estão acima do estoque mínimo configurado.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(metrics.urgentParts, key = { it.id }) { part ->
        UrgentRestockCard(
          part = part,
          onRestockClick = { onRestockClick(part) },
        )
      }
    }
  }

  val targetBrand = brandPendingDeletion
  if (targetBrand != null) {
    AlertDialog(
      onDismissRequest = { brandPendingDeletion = null },
      title = { Text("Remover marca?") },
      text = {
        Text(
          "Deseja remover \"${targetBrand.name}\" da sua lista de marcas personalizadas? As peças já cadastradas com esta marca não serão excluídas."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            brandPendingDeletion = null
            onDeleteCustomBrand(targetBrand)
          },
          colors = ButtonDefaults.buttonColors(containerColor = CoralCritical),
        ) {
          Text("Remover")
        }
      },
      dismissButton = {
        TextButton(onClick = { brandPendingDeletion = null }) {
          Text("Cancelar")
        }
      },
    )
  }
}

@Composable
private fun AccountCard(
  user: FirebaseUser,
  onSignOutClick: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (user.photoUrl != null) {
          AsyncImage(
            model = user.photoUrl,
            contentDescription = "Foto da conta Google",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(46.dp)
              .clip(CircleShape),
          )
        } else {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = CircleShape,
            modifier = Modifier.size(46.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = user.displayName?.takeIf { it.isNotBlank() } ?: "Técnico Samuka Cell",
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = user.email.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      OutlinedButton(
        onClick = onSignOutClick,
        colors = ButtonDefaults.outlinedButtonColors(
          contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier
          .height(44.dp)
          .testTag("sign_out_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ExitToApp,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.sign_out), style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
private fun MetricTile(
  title: String,
  value: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  accent: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MonoMetricStyle.copy(
          fontSize = MaterialTheme.typography.titleLarge.fontSize,
        ),
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun CategoryDistributionCard(
  breakdowns: List<CategoryBreakdown>,
) {
  val maxUnits = (breakdowns.maxOfOrNull { it.totalUnits } ?: 1L).coerceAtLeast(1L)
  val trackColor = MaterialTheme.colorScheme.surfaceVariant
  val barColor = MaterialTheme.colorScheme.primary

  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Distribuição por Categoria",
        style = MaterialTheme.typography.titleMedium,
      )
      breakdowns.forEach { item ->
        val ratio = (item.totalUnits.toFloat() / maxUnits.toFloat()).coerceIn(0.05f, 1f)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = item.category.icon(),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = item.category.labelPt,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
              )
            }
            Text(
              text = "${item.totalUnits} un. • ${formatBrl(item.totalCostValue)}",
              style = MonoLabelStyle,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Canvas(
            modifier = Modifier
              .fillMaxWidth()
              .height(8.dp),
          ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
              color = trackColor,
              size = size,
              cornerRadius = radius,
            )
            drawRoundRect(
              color = barColor,
              size = Size(width = size.width * ratio, height = size.height),
              cornerRadius = radius,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun UrgentRestockCard(
  part: CellPart,
  onRestockClick: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      1.dp,
      if (part.isOutOfStock) CoralCritical.copy(alpha = 0.55f)
      else AmberLow.copy(alpha = 0.55f),
    ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = part.name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = "${part.brand} • ${part.compatibleModel}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StockStatusBadge(part = part)
          Text(
            text = "Atual: ${part.quantity} / Mín: ${part.minStock}",
            style = MonoLabelStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(modifier = Modifier.width(10.dp))

      FilledTonalButton(
        onClick = onRestockClick,
        modifier = Modifier.height(44.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.AddShoppingCart,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Repor")
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrandsManagementCard(
  availableBrands: List<String>,
  customBrands: List<CustomBrand>,
  onAddBrandClick: () -> Unit,
  onRequestDeleteBrand: (CustomBrand) -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Smartphone,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column {
            Text(
              text = "Marcas de Celulares",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "${availableBrands.size} marcas disponíveis (${customBrands.size} personalizadas)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        FilledTonalButton(
          onClick = onAddBrandClick,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("summary_add_brand_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("Adicionar")
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        availableBrands.forEach { brandName ->
          val customMatch = customBrands.firstOrNull { it.name.equals(brandName, ignoreCase = true) }
          if (customMatch != null) {
            InputChip(
              selected = false,
              onClick = { onRequestDeleteBrand(customMatch) },
              label = { Text(customMatch.name, style = MaterialTheme.typography.labelMedium) },
              trailingIcon = {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Remover marca ${customMatch.name}",
                  modifier = Modifier.size(16.dp),
                )
              },
              modifier = Modifier.testTag("custom_brand_chip_${customMatch.id}"),
            )
          } else {
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Text(
                text = brandName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              )
            }
          }
        }
      }

      if (customBrands.isNotEmpty()) {
        Text(
          text = "Toque no × de uma marca personalizada para removê-la.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
