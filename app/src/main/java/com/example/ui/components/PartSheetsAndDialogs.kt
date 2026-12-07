package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import com.example.data.model.CellPart
import com.example.data.model.MovementType
import com.example.data.model.PartCategory
import com.example.data.model.PartFormInput
import com.example.data.model.categoryEnum
import com.example.ui.theme.AmberLow
import com.example.ui.theme.CoralCritical
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.MonoMetricStyle

private val quickQualities = listOf("Original", "OLED", "Incell", "1ª Linha", "OEM")
private val quickReasonsIn = listOf("Compra fornecedor", "Reposição semanal", "Devolução OS")
private val quickReasonsOut = listOf("OS #", "Venda balcão", "Peça com defeito")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PartFormModalSheet(
  editingPart: CellPart?,
  availableBrands: List<String>,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onAddBrand: (String, (String) -> Unit) -> Unit,
  onSubmit: (PartFormInput) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var name by remember(editingPart) { mutableStateOf(editingPart?.name.orEmpty()) }
  var category by remember(editingPart) {
    mutableStateOf(editingPart?.categoryEnum ?: PartCategory.DISPLAY)
  }
  var brand by remember(editingPart) { mutableStateOf(editingPart?.brand.orEmpty()) }
  var compatibleModel by remember(editingPart) {
    mutableStateOf(editingPart?.compatibleModel.orEmpty())
  }
  var sku by remember(editingPart) { mutableStateOf(editingPart?.sku.orEmpty()) }
  var quality by remember(editingPart) { mutableStateOf(editingPart?.quality.orEmpty()) }
  var location by remember(editingPart) { mutableStateOf(editingPart?.location.orEmpty()) }
  var quantityText by remember(editingPart) {
    mutableStateOf(editingPart?.quantity?.toString() ?: "1")
  }
  var minStockText by remember(editingPart) {
    mutableStateOf(editingPart?.minStock?.toString() ?: "2")
  }
  var costText by remember(editingPart) {
    mutableStateOf(
      if (editingPart != null && editingPart.costPrice > 0.0) {
        editingPart.costPrice.toString()
      } else {
        ""
      }
    )
  }
  var saleText by remember(editingPart) {
    mutableStateOf(
      if (editingPart != null && editingPart.salePrice > 0.0) {
        editingPart.salePrice.toString()
      } else {
        ""
      }
    )
  }
  var notes by remember(editingPart) { mutableStateOf(editingPart?.notes.orEmpty()) }
  var photoBase64 by remember(editingPart) { mutableStateOf(editingPart?.photoBase64.orEmpty()) }
  var isProcessingPhoto by remember { mutableStateOf(false) }
  var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
  var showAddBrandDialog by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val handleSelectedUri: (Uri) -> Unit = { uri ->
    isProcessingPhoto = true
    validationError = null
    scope.launch {
      val encoded = encodeUriToPartPhotoBase64(context, uri)
      isProcessingPhoto = false
      if (encoded != null) {
        photoBase64 = encoded
      } else {
        validationError = "Não foi possível processar a foto selecionada."
      }
    }
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri ->
      if (uri != null) {
        handleSelectedUri(uri)
      }
    },
  )

  val takePictureLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture(),
    onResult = { success ->
      val uri = pendingCameraUri
      pendingCameraUri = null
      if (success && uri != null) {
        handleSelectedUri(uri)
      }
    },
  )

  val launchCamera: () -> Unit = {
    val uri = createTempCameraImageUri(context)
    pendingCameraUri = uri
    takePictureLauncher.launch(uri)
  }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
    onResult = { granted ->
      if (granted) {
        launchCamera()
      } else {
        validationError = "Permissão de câmera negada. Use a galeria para selecionar a foto."
      }
    },
  )

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .navigationBarsPadding()
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = if (editingPart == null) "Cadastrar Nova Peça" else "Editar Peça",
        style = MaterialTheme.typography.headlineSmall,
      )

      // Part Photo Picker / Camera Card
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.size(84.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              when {
                isProcessingPhoto -> CircularProgressIndicator(
                  modifier = Modifier.size(26.dp),
                  strokeWidth = 2.5.dp,
                )
                photoBase64.isNotBlank() -> PartPhotoImage(
                  photoBase64 = photoBase64,
                  contentDescription = "Foto da peça selecionada",
                  modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp)),
                )
                else -> Icon(
                  imageVector = Icons.Filled.PhotoCamera,
                  contentDescription = "Sem foto da peça",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(30.dp),
                )
              }
            }
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Foto da peça (opcional)",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            )
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedButton(
                onClick = {
                  val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                  ) == PackageManager.PERMISSION_GRANTED
                  if (hasPermission) {
                    launchCamera()
                  } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                  }
                },
                enabled = !isProcessingPhoto && !isSubmitting,
                modifier = Modifier
                  .height(40.dp)
                  .testTag("part_photo_camera_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.PhotoCamera,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text("Câmera", style = MaterialTheme.typography.labelMedium)
              }

              OutlinedButton(
                onClick = {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                enabled = !isProcessingPhoto && !isSubmitting,
                modifier = Modifier
                  .height(40.dp)
                  .testTag("part_photo_gallery_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.PhotoLibrary,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text("Galeria", style = MaterialTheme.typography.labelMedium)
              }
            }

            if (photoBase64.isNotBlank()) {
              TextButton(
                onClick = { photoBase64 = "" },
                enabled = !isProcessingPhoto && !isSubmitting,
                colors = ButtonDefaults.textButtonColors(contentColor = CoralCritical),
                modifier = Modifier.height(34.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.DeleteOutline,
                  contentDescription = null,
                  modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Remover foto", style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }
      }

      Text(
        text = "Categoria",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PartCategory.entries.forEach { cat ->
          FilterChip(
            selected = category == cat,
            onClick = { category = cat },
            label = { Text(cat.shortLabelPt) },
            leadingIcon = {
              Icon(
                imageVector = cat.icon(),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
          )
        }
      }

      OutlinedTextField(
        value = name,
        onValueChange = { if (it.length <= 80) name = it; validationError = null },
        label = { Text("Nome da peça *") },
        placeholder = { Text("Ex: Tela OLED iPhone 13") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("part_name_input"),
      )

      OutlinedTextField(
        value = brand,
        onValueChange = { if (it.length <= 40) brand = it; validationError = null },
        label = { Text("Marca / Fabricante *") },
        placeholder = { Text("Ex: Apple, Samsung, Xiaomi") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("part_brand_input"),
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        availableBrands.forEach { suggestion ->
          FilterChip(
            selected = brand.equals(suggestion, ignoreCase = true),
            onClick = { brand = suggestion; validationError = null },
            label = { Text(suggestion, style = MaterialTheme.typography.labelMedium) },
          )
        }
        AssistChip(
          onClick = { showAddBrandDialog = true },
          enabled = !isSubmitting,
          label = { Text("Nova marca", style = MaterialTheme.typography.labelMedium) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = "Adicionar nova marca",
              modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
          },
          modifier = Modifier.testTag("add_brand_chip"),
        )
      }

      OutlinedTextField(
        value = compatibleModel,
        onValueChange = { if (it.length <= 60) compatibleModel = it; validationError = null },
        label = { Text("Modelo(s) compatível(is) *") },
        placeholder = { Text("Ex: Galaxy A54 5G (SM-A546)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("part_model_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = sku,
          onValueChange = { if (it.length <= 32) sku = it.uppercase() },
          label = { Text("Código SKU") },
          placeholder = { Text("APL-13-OLED") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = location,
          onValueChange = { if (it.length <= 40) location = it },
          label = { Text("Gaveta / Local") },
          placeholder = { Text("Gaveta B2") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }

      OutlinedTextField(
        value = quality,
        onValueChange = { if (it.length <= 30) quality = it },
        label = { Text("Qualidade / Linha") },
        placeholder = { Text("Ex: Original, OLED, Incell") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        quickQualities.forEach { q ->
          FilterChip(
            selected = quality.equals(q, ignoreCase = true),
            onClick = { quality = q },
            label = { Text(q, style = MaterialTheme.typography.labelMedium) },
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = quantityText,
          onValueChange = { value ->
            quantityText = value.filter { it.isDigit() }.take(6)
            validationError = null
          },
          label = { Text("Quantidade *") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier
            .weight(1f)
            .testTag("part_quantity_input"),
        )
        OutlinedTextField(
          value = minStockText,
          onValueChange = { value ->
            minStockText = value.filter { it.isDigit() }.take(6)
            validationError = null
          },
          label = { Text("Estoque mínimo") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(1f),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = costText,
          onValueChange = { value ->
            costText = sanitizeDecimalInput(value)
          },
          label = { Text("Custo (R$)") },
          placeholder = { Text("0.00") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = saleText,
          onValueChange = { value ->
            saleText = sanitizeDecimalInput(value)
          },
          label = { Text("Venda / OS (R$)") },
          placeholder = { Text("0.00") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
        )
      }

      OutlinedTextField(
        value = notes,
        onValueChange = { if (it.length <= 300) notes = it },
        label = { Text("Observações técnicas") },
        placeholder = { Text("Fornecedor, garantia ou compatibilidade extra") },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth(),
      )

      if (validationError != null) {
        Text(
          text = validationError.orEmpty(),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          enabled = !isSubmitting,
          modifier = Modifier
            .weight(1f)
            .height(50.dp),
        ) {
          Text("Cancelar")
        }
        Button(
          onClick = {
            val cleanName = name.trim()
            val cleanBrand = brand.trim()
            val cleanModel = compatibleModel.trim()
            val qty = quantityText.toLongOrNull()
            val minQty = minStockText.toLongOrNull() ?: 0L
            val cost = costText.replace(',', '.').toDoubleOrNull() ?: 0.0
            val sale = saleText.replace(',', '.').toDoubleOrNull() ?: 0.0

            when {
              cleanName.isEmpty() -> validationError = "Informe o nome da peça."
              cleanBrand.isEmpty() -> validationError = "Informe a marca do aparelho."
              cleanModel.isEmpty() -> validationError = "Informe o modelo compatível."
              qty == null || qty < 0L -> validationError = "Informe uma quantidade válida."
              else -> {
                onSubmit(
                  PartFormInput(
                    name = cleanName,
                    category = category,
                    brand = cleanBrand,
                    compatibleModel = cleanModel,
                    sku = sku.trim(),
                    quality = quality.trim(),
                    location = location.trim(),
                    quantity = qty.coerceIn(0L, 999_999L),
                    minStock = minQty.coerceIn(0L, 999_999L),
                    costPrice = cost.coerceIn(0.0, 9_999_999.0),
                    salePrice = sale.coerceIn(0.0, 9_999_999.0),
                    notes = notes.trim(),
                    photoBase64 = photoBase64,
                  )
                )
              }
            }
          },
          enabled = !isSubmitting && !isProcessingPhoto,
          modifier = Modifier
            .weight(1.4f)
            .height(50.dp)
            .testTag("save_part_button"),
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.dp,
            )
          } else {
            Text(if (editingPart == null) "Salvar Peça" else "Atualizar Peça")
          }
        }
      }
    }
  }

  if (showAddBrandDialog) {
    AddBrandDialog(
      isSubmitting = isSubmitting,
      onDismiss = { showAddBrandDialog = false },
      onConfirm = { newBrandName ->
        onAddBrand(newBrandName) { savedBrand ->
          brand = savedBrand
          validationError = null
          showAddBrandDialog = false
        }
      },
    )
  }
}

@Composable
fun AddBrandDialog(
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var brandName by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    title = { Text("Adicionar Marca") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Cadastre uma nova fabricante de celulares para usar nos seus itens e filtros.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = brandName,
          onValueChange = {
            if (it.length <= 40) {
              brandName = it
              errorText = null
            }
          },
          label = { Text("Nome da marca *") },
          placeholder = { Text("Ex: Tecno, Honor, Google Pixel") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_name_input"),
        )
        if (errorText != null) {
          Text(
            text = errorText.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val clean = brandName.trim()
          if (clean.isEmpty()) {
            errorText = "Informe o nome da marca."
          } else {
            onConfirm(clean)
          }
        },
        enabled = !isSubmitting,
        modifier = Modifier.testTag("confirm_add_brand_button"),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
          )
        } else {
          Text("Adicionar")
        }
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        enabled = !isSubmitting,
      ) {
        Text("Cancelar")
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartDetailModalSheet(
  part: CellPart,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onQuickAdjust: (Long) -> Unit,
  onOpenMovementDialog: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var showDeleteConfirm by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .navigationBarsPadding()
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      if (part.photoBase64.isNotBlank()) {
        Surface(
          shape = MaterialTheme.shapes.large,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .fillMaxWidth()
            .height(190.dp),
        ) {
          PartPhotoImage(
            photoBase64 = part.photoBase64,
            contentDescription = "Foto da peça ${part.name}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }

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
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.size(48.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = part.categoryEnum.icon(),
                contentDescription = part.categoryEnum.labelPt,
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = part.name,
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "${part.brand} • ${part.compatibleModel}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        StockStatusBadge(part = part)
      }

      // Stock stepper panel
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "Saldo em estoque",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "${part.quantity} un.",
              style = MonoMetricStyle,
              color = stockAccentColor(part, MaterialTheme.colorScheme.onSurface),
            )
            Text(
              text = "Mínimo alerta: ${part.minStock} un.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              IconButton(
                onClick = { onQuickAdjust(-1L) },
                enabled = part.quantity > 0L && !isSubmitting,
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.Remove, contentDescription = "Remover 1 unidade")
              }
            }
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(12.dp),
            ) {
              IconButton(
                onClick = { onQuickAdjust(1L) },
                enabled = !isSubmitting,
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  Icons.Filled.Add,
                  contentDescription = "Adicionar 1 unidade",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }

      // Specs grid
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DetailRow("Categoria", part.categoryEnum.labelPt)
        if (part.sku.isNotBlank()) DetailRow("Código SKU", part.sku, mono = true)
        if (part.quality.isNotBlank()) DetailRow("Qualidade", part.quality)
        if (part.location.isNotBlank()) DetailRow("Localização", part.location)
        DetailRow("Custo unitário", formatBrl(part.costPrice), mono = true)
        DetailRow("Valor de venda / OS", formatBrl(part.salePrice), mono = true)
        if (part.salePrice > 0.0 && part.costPrice > 0.0) {
          val profit = part.salePrice - part.costPrice
          val margin = (profit / part.salePrice) * 100.0
          DetailRow(
            "Lucro estimado",
            "${formatBrl(profit)} (${String.format("%.0f", margin)}%)",
            mono = true,
          )
        }
        if (part.notes.isNotBlank()) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Text(
            text = "Observações",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = part.notes,
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }

      Button(
        onClick = onOpenMovementDialog,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp),
      ) {
        Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Registrar Entrada / Saída / OS")
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onEdit,
          modifier = Modifier
            .weight(1f)
            .height(48.dp),
        ) {
          Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Editar")
        }
        OutlinedButton(
          onClick = { showDeleteConfirm = true },
          colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralCritical),
          border = BorderStroke(1.dp, CoralCritical.copy(alpha = 0.5f)),
          modifier = Modifier
            .weight(1f)
            .height(48.dp),
        ) {
          Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Excluir")
        }
      }
    }
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Excluir peça?") },
      text = { Text("Deseja remover \"${part.name}\" do estoque? Esta ação não pode ser desfeita.") },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            onDelete()
          },
          colors = ButtonDefaults.buttonColors(containerColor = CoralCritical),
        ) {
          Text("Excluir")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text("Cancelar")
        }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovementDialog(
  parts: List<CellPart>,
  initialPart: CellPart?,
  initialType: MovementType = MovementType.IN,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (part: CellPart, type: MovementType, amountOrTarget: Long, reason: String) -> Unit,
) {
  var selectedPart by remember(initialPart, parts) {
    mutableStateOf(initialPart ?: parts.firstOrNull())
  }
  var partDropdownExpanded by remember { mutableStateOf(false) }
  var movementType by remember(initialType) { mutableStateOf(initialType) }
  var amountText by remember { mutableStateOf("1") }
  var reason by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Registrar Movimentação") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (initialPart == null && parts.isNotEmpty()) {
          ExposedDropdownMenuBox(
            expanded = partDropdownExpanded,
            onExpandedChange = { partDropdownExpanded = !partDropdownExpanded },
          ) {
            OutlinedTextField(
              value = selectedPart?.let { "${it.name} (${it.quantity} un.)" }.orEmpty(),
              onValueChange = {},
              readOnly = true,
              label = { Text("Peça") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partDropdownExpanded) },
              modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
            )
            ExposedDropdownMenu(
              expanded = partDropdownExpanded,
              onDismissRequest = { partDropdownExpanded = false },
            ) {
              parts.forEach { part ->
                DropdownMenuItem(
                  text = { Text("${part.name} • ${part.compatibleModel} (${part.quantity} un.)") },
                  onClick = {
                    selectedPart = part
                    partDropdownExpanded = false
                    errorText = null
                  },
                )
              }
            }
          }
        } else if (selectedPart != null) {
          Text(
            text = "${selectedPart!!.name} • Saldo atual: ${selectedPart!!.quantity} un.",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          MovementType.entries.forEachIndexed { index, type ->
            SegmentedButton(
              selected = movementType == type,
              onClick = {
                movementType = type
                errorText = null
                if (type == MovementType.ADJUSTMENT && selectedPart != null) {
                  amountText = selectedPart!!.quantity.toString()
                } else if (amountText == "0") {
                  amountText = "1"
                }
              },
              shape = SegmentedButtonDefaults.itemShape(index = index, count = MovementType.entries.size),
              icon = {
                Icon(
                  imageVector = when (type) {
                    MovementType.IN -> Icons.Filled.ArrowDownward
                    MovementType.OUT -> Icons.Filled.ArrowUpward
                    MovementType.ADJUSTMENT -> Icons.Filled.Tune
                  },
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
            ) {
              Text(type.labelPt, style = MaterialTheme.typography.labelMedium)
            }
          }
        }

        OutlinedTextField(
          value = amountText,
          onValueChange = {
            amountText = it.filter { ch -> ch.isDigit() }.take(6)
            errorText = null
          },
          label = {
            Text(
              if (movementType == MovementType.ADJUSTMENT) "Novo saldo total"
              else "Quantidade"
            )
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = reason,
          onValueChange = { if (it.length <= 120) reason = it },
          label = { Text("Motivo / Ordem de Serviço") },
          placeholder = {
            Text(
              when (movementType) {
                MovementType.IN -> "Ex: Compra fornecedor NF 412"
                MovementType.OUT -> "Ex: OS #1042 - Troca de tela"
                MovementType.ADJUSTMENT -> "Ex: Contagem de prateleira"
              }
            )
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        val quickPresets = when (movementType) {
          MovementType.IN -> quickReasonsIn
          MovementType.OUT -> quickReasonsOut
          MovementType.ADJUSTMENT -> listOf("Inventário físico", "Correção de erro")
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          quickPresets.forEach { preset ->
            FilterChip(
              selected = reason == preset,
              onClick = { reason = preset },
              label = { Text(preset, style = MaterialTheme.typography.labelMedium) },
            )
          }
        }

        if (errorText != null) {
          Text(
            text = errorText.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val part = selectedPart
          val value = amountText.toLongOrNull()
          when {
            part == null -> errorText = "Selecione uma peça."
            value == null -> errorText = "Informe um número válido."
            movementType != MovementType.ADJUSTMENT && value <= 0L ->
              errorText = "Quantidade deve ser maior que zero."
            movementType == MovementType.OUT && value > part.quantity ->
              errorText = "Estoque insuficiente (atual: ${part.quantity} un.)."
            movementType == MovementType.ADJUSTMENT && value == part.quantity ->
              errorText = "O novo saldo é igual ao saldo atual."
            else -> onConfirm(part, movementType, value, reason)
          }
        },
        enabled = !isSubmitting && selectedPart != null,
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        } else {
          Text("Confirmar")
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isSubmitting) {
        Text("Cancelar")
      }
    },
  )
}

@Composable
private fun DetailRow(
  label: String,
  value: String,
  mono: Boolean = false,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = if (mono) MonoLabelStyle.copy(fontWeight = FontWeight.SemiBold)
      else MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

private fun sanitizeDecimalInput(input: String): String {
  val normalized = input.replace(',', '.')
  val builder = StringBuilder()
  var dotSeen = false
  for (ch in normalized) {
    if (ch.isDigit()) {
      builder.append(ch)
    } else if (ch == '.' && !dotSeen) {
      dotSeen = true
      builder.append(ch)
    }
  }
  return builder.toString().take(10)
}
