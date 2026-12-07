package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CellPart
import com.example.data.model.PartCategory
import com.example.data.model.categoryEnum
import com.example.ui.components.PartPhotoImage
import com.example.ui.components.StockStatusBadge
import com.example.ui.components.formatBrl
import com.example.ui.components.icon
import com.example.ui.components.stockAccentColor
import com.example.ui.theme.AmberLow
import com.example.ui.theme.CoralCritical
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.viewmodel.InventoryMetrics
import com.example.ui.viewmodel.StockStatusFilter
import com.example.ui.viewmodel.UiState

@Composable
fun InventoryScreen(
  partsState: UiState<List<CellPart>>,
  filteredParts: List<CellPart>,
  metrics: InventoryMetrics,
  searchQuery: String,
  selectedCategory: PartCategory?,
  availableBrands: List<String>,
  selectedBrand: String?,
  stockStatusFilter: StockStatusFilter,
  onSearchQueryChange: (String) -> Unit,
  onSelectCategory: (PartCategory?) -> Unit,
  onSelectBrand: (String?) -> Unit,
  onSelectStatusFilter: (StockStatusFilter) -> Unit,
  onPartClick: (CellPart) -> Unit,
  onQuickAdjust: (CellPart, Long) -> Unit,
  onAddPartClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var brandMenuExpanded by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxSize()) {
    // Compact KPI Header Strip
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      KpiMiniCard(
        label = "Unidades",
        value = metrics.totalUnits.toString(),
        accent = MaterialTheme.colorScheme.primary,
        modifier = Modifier.weight(1f),
        onClick = { onSelectStatusFilter(StockStatusFilter.ALL) },
      )
      val alertTotal = metrics.lowStockCount + metrics.outOfStockCount
      KpiMiniCard(
        label = "Alertas",
        value = alertTotal.toString(),
        accent = if (metrics.outOfStockCount > 0) CoralCritical
        else if (alertTotal > 0) AmberLow
        else MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.weight(1f),
        onClick = {
          onSelectStatusFilter(
            if (stockStatusFilter == StockStatusFilter.LOW_OR_OUT) StockStatusFilter.ALL
            else StockStatusFilter.LOW_OR_OUT
          )
        },
      )
      KpiMiniCard(
        label = "Custo Total",
        value = formatBrl(metrics.totalCostValue),
        accent = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1.35f),
        onClick = {},
      )
    }

    // Search Box
    OutlinedTextField(
      value = searchQuery,
      onValueChange = onSearchQueryChange,
      placeholder = { Text(stringResource(R.string.search_parts_hint)) },
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
      trailingIcon = {
        if (searchQuery.isNotEmpty()) {
          IconButton(onClick = { onSearchQueryChange("") }) {
            Icon(Icons.Filled.Clear, contentDescription = "Limpar busca")
          }
        }
      },
      singleLine = true,
      shape = MaterialTheme.shapes.medium,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 4.dp)
        .testTag("search_parts_input"),
    )

    // Filter Chips Row (Status + Categories)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = stockStatusFilter == StockStatusFilter.LOW_OR_OUT,
        onClick = {
          onSelectStatusFilter(
            if (stockStatusFilter == StockStatusFilter.LOW_OR_OUT) StockStatusFilter.ALL
            else StockStatusFilter.LOW_OR_OUT
          )
        },
        label = { Text("Reposição (${metrics.lowStockCount + metrics.outOfStockCount})") },
        leadingIcon = {
          Icon(
            imageVector = Icons.Filled.WarningAmber,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        },
      )
      Box {
        FilterChip(
          selected = selectedBrand != null,
          onClick = { brandMenuExpanded = true },
          label = { Text(selectedBrand?.let { "Marca: $it" } ?: "Marca: Todas") },
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Smartphone,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          trailingIcon = {
            Icon(
              imageVector = Icons.Filled.ArrowDropDown,
              contentDescription = "Selecionar marca",
              modifier = Modifier.size(18.dp),
            )
          },
          modifier = Modifier.testTag("brand_filter_chip"),
        )
        DropdownMenu(
          expanded = brandMenuExpanded,
          onDismissRequest = { brandMenuExpanded = false },
        ) {
          DropdownMenuItem(
            text = { Text("Todas as marcas") },
            leadingIcon = {
              if (selectedBrand == null) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
              }
            },
            onClick = {
              onSelectBrand(null)
              brandMenuExpanded = false
            },
          )
          availableBrands.forEach { brandName ->
            val isSelected = selectedBrand.equals(brandName, ignoreCase = true)
            DropdownMenuItem(
              text = { Text(brandName) },
              leadingIcon = {
                if (isSelected) {
                  Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                }
              },
              onClick = {
                onSelectBrand(brandName)
                brandMenuExpanded = false
              },
            )
          }
        }
      }
      FilterChip(
        selected = selectedCategory == null,
        onClick = { onSelectCategory(null) },
        label = { Text("Todas") },
      )
      PartCategory.entries.forEach { category ->
        FilterChip(
          selected = selectedCategory == category,
          onClick = { onSelectCategory(category) },
          label = { Text(category.shortLabelPt) },
          leadingIcon = {
            Icon(
              imageVector = category.icon(),
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
        )
      }
    }

    // Content body
    when (partsState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.ErrorOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(40.dp),
            )
            Text(
              text = partsState.message,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
      is UiState.Success -> {
        if (partsState.data.isEmpty()) {
          EmptyStockState(onAddPartClick = onAddPartClick)
        } else if (filteredParts.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Inventory2,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp),
              )
              Text(
                text = "Nenhuma peça encontrada com os filtros atuais.",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = "Limpe a busca ou troque a categoria ou marca selecionada.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(filteredParts, key = { it.id }) { part ->
              PartCard(
                part = part,
                onClick = { onPartClick(part) },
                onDecrement = { onQuickAdjust(part, -1L) },
                onIncrement = { onQuickAdjust(part, 1L) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun KpiMiniCard(
  label: String,
  value: String,
  accent: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier
      .clip(MaterialTheme.shapes.medium)
      .clickable(onClick = onClick),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun PartCard(
  part: CellPart,
  onClick: () -> Unit,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.medium)
      .clickable(onClick = onClick)
      .testTag("part_card_${part.id}"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.size(48.dp),
          ) {
            PartPhotoImage(
              photoBase64 = part.photoBase64,
              contentDescription = "Foto de ${part.name}",
              modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp)),
              fallback = {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                  Icon(
                    imageVector = part.categoryEnum.icon(),
                    contentDescription = part.categoryEnum.labelPt,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                  )
                }
              },
            )
          }
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = part.name,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = buildString {
                append(part.brand)
                append(" • ")
                append(part.compatibleModel)
                if (part.quality.isNotBlank()) {
                  append(" • ")
                  append(part.quality)
                }
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        StockStatusBadge(part = part)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (part.sku.isNotBlank()) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = part.sku,
                  style = MonoLabelStyle,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
            if (part.location.isNotBlank()) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Place,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = part.location,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Custo ${formatBrl(part.costPrice)}",
              style = MonoLabelStyle,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (part.salePrice > 0.0) {
              Text(
                text = "OS ${formatBrl(part.salePrice)}",
                style = MonoLabelStyle.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }

        // Quick-adjust stepper
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onDecrement,
              enabled = part.quantity > 0L,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Filled.Remove,
                contentDescription = "Dar baixa de 1 unidade",
                modifier = Modifier.size(18.dp),
              )
            }
            Text(
              text = part.quantity.toString(),
              style = MonoMetricStyle.copy(
                fontSize = MaterialTheme.typography.titleLarge.fontSize,
              ),
              color = stockAccentColor(part, MaterialTheme.colorScheme.onSurface),
              modifier = Modifier.padding(horizontal = 4.dp),
            )
            IconButton(
              onClick = onIncrement,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Adicionar 1 unidade",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyStockState(
  onAddPartClick: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_parts_workbench),
      contentDescription = "Ilustração de bancada com peças de celular",
      modifier = Modifier
        .fillMaxWidth(0.85f)
        .height(160.dp)
        .clip(MaterialTheme.shapes.large),
      contentScale = ContentScale.Crop,
    )
    Spacer(modifier = Modifier.height(20.dp))
    Text(
      text = stringResource(R.string.empty_stock_title),
      style = MaterialTheme.typography.headlineSmall,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = stringResource(R.string.empty_stock_subtitle),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(20.dp))
    Button(
      onClick = onAddPartClick,
      modifier = Modifier
        .height(48.dp)
        .testTag("empty_add_part_button"),
    ) {
      Icon(Icons.Filled.Add, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text("Cadastrar primeira peça")
    }
  }
}
