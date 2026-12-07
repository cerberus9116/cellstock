package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firestore.InventoryRepository
import com.example.data.model.CellPart
import com.example.data.model.CustomBrand
import com.example.data.model.DEFAULT_PHONE_BRANDS
import com.example.data.model.MovementType
import com.example.data.model.PartCategory
import com.example.data.model.PartFormInput
import com.example.data.model.StockMovement
import com.example.data.model.categoryEnum
import com.example.data.model.isLowStock
import com.example.data.model.isOutOfStock
import com.example.data.model.typeEnum
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class InventoryTab {
  STOCK,
  MOVEMENTS,
  SUMMARY,
}

enum class StockStatusFilter(val labelPt: String) {
  ALL("Todos"),
  LOW_OR_OUT("Reposição"),
  OUT_OF_STOCK("Zerados"),
}

enum class MovementFilter(val labelPt: String) {
  ALL("Todas"),
  IN("Entradas"),
  OUT("Saídas"),
  ADJUSTMENT("Ajustes"),
}

data class CategoryBreakdown(
  val category: PartCategory,
  val skuCount: Int,
  val totalUnits: Long,
  val totalCostValue: Double,
)

data class InventoryMetrics(
  val totalSkus: Int = 0,
  val totalUnits: Long = 0L,
  val lowStockCount: Int = 0,
  val outOfStockCount: Int = 0,
  val totalCostValue: Double = 0.0,
  val totalSaleValue: Double = 0.0,
  val urgentParts: List<CellPart> = emptyList(),
  val categoryBreakdown: List<CategoryBreakdown> = emptyList(),
)

class InventoryViewModel(
  private val repository: InventoryRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _selectedCategory = MutableStateFlow<PartCategory?>(null)
  val selectedCategory: StateFlow<PartCategory?> = _selectedCategory.asStateFlow()

  private val _selectedBrand = MutableStateFlow<String?>(null)
  val selectedBrand: StateFlow<String?> = _selectedBrand.asStateFlow()

  private val _stockStatusFilter = MutableStateFlow(StockStatusFilter.ALL)
  val stockStatusFilter: StateFlow<StockStatusFilter> = _stockStatusFilter.asStateFlow()

  private val _movementFilter = MutableStateFlow(MovementFilter.ALL)
  val movementFilter: StateFlow<MovementFilter> = _movementFilter.asStateFlow()

  private val _isSubmitting = MutableStateFlow(false)
  val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

  private val _events = Channel<String>(Channel.BUFFERED)
  val events = _events.receiveAsFlow()

  val partsState: StateFlow<UiState<List<CellPart>>> = repository.observeParts(currentUserId)
    .map<List<CellPart>, UiState<List<CellPart>>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error observing parts", rootError)
      emit(UiState.Error(rootError.localizedMessage ?: "Falha ao carregar peças do estoque."))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading,
    )

  val movementsState: StateFlow<UiState<List<StockMovement>>> = repository.observeMovements(currentUserId)
    .map<List<StockMovement>, UiState<List<StockMovement>>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error observing movements", rootError)
      emit(UiState.Error(rootError.localizedMessage ?: "Falha ao carregar movimentações."))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading,
    )

  val customBrands: StateFlow<List<CustomBrand>> = repository.observeBrands(currentUserId)
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error observing brands", rootError)
      emit(emptyList())
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList(),
    )

  val availableBrands: StateFlow<List<String>> = combine(
    partsState,
    customBrands,
  ) { state, custom ->
    val seen = linkedMapOf<String, String>()
    DEFAULT_PHONE_BRANDS.forEach { seen.putIfAbsent(it.lowercase(), it) }
    custom.forEach { brand ->
      val clean = brand.name.trim()
      if (clean.isNotEmpty()) seen.putIfAbsent(clean.lowercase(), clean)
    }
    val parts = (state as? UiState.Success)?.data ?: emptyList()
    parts.forEach { part ->
      val clean = part.brand.trim()
      if (clean.isNotEmpty()) seen.putIfAbsent(clean.lowercase(), clean)
    }
    seen.values.toList()
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
    initialValue = DEFAULT_PHONE_BRANDS,
  )

  val filteredParts: StateFlow<List<CellPart>> = combine(
    partsState,
    _searchQuery,
    _selectedCategory,
    _selectedBrand,
    _stockStatusFilter,
  ) { state, query, category, brandFilter, statusFilter ->
    val allParts = (state as? UiState.Success)?.data ?: emptyList()
    val q = query.trim().lowercase()
    allParts.filter { part ->
      val matchesQuery = q.isEmpty() ||
        part.name.lowercase().contains(q) ||
        part.brand.lowercase().contains(q) ||
        part.compatibleModel.lowercase().contains(q) ||
        part.sku.lowercase().contains(q) ||
        part.location.lowercase().contains(q)
      val matchesCategory = category == null || part.categoryEnum == category
      val matchesBrand = brandFilter == null || part.brand.trim().equals(brandFilter, ignoreCase = true)
      val matchesStatus = when (statusFilter) {
        StockStatusFilter.ALL -> true
        StockStatusFilter.LOW_OR_OUT -> part.isLowStock || part.isOutOfStock
        StockStatusFilter.OUT_OF_STOCK -> part.isOutOfStock
      }
      matchesQuery && matchesCategory && matchesBrand && matchesStatus
    }
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
    initialValue = emptyList(),
  )

  val filteredMovements: StateFlow<List<StockMovement>> = combine(
    movementsState,
    _movementFilter,
  ) { state, filter ->
    val all = (state as? UiState.Success)?.data ?: emptyList()
    when (filter) {
      MovementFilter.ALL -> all
      MovementFilter.IN -> all.filter { it.typeEnum == MovementType.IN }
      MovementFilter.OUT -> all.filter { it.typeEnum == MovementType.OUT }
      MovementFilter.ADJUSTMENT -> all.filter { it.typeEnum == MovementType.ADJUSTMENT }
    }
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
    initialValue = emptyList(),
  )

  val metrics: StateFlow<InventoryMetrics> = partsState
    .map { state ->
      val parts = (state as? UiState.Success)?.data ?: emptyList()
      if (parts.isEmpty()) {
        InventoryMetrics()
      } else {
        val urgent = parts
          .filter { it.isOutOfStock || it.isLowStock }
          .sortedWith(compareBy<CellPart> { it.quantity }.thenBy { it.name.lowercase() })

        val breakdown = PartCategory.entries.mapNotNull { cat ->
          val items = parts.filter { it.categoryEnum == cat }
          if (items.isEmpty()) null
          else CategoryBreakdown(
            category = cat,
            skuCount = items.size,
            totalUnits = items.sumOf { it.quantity },
            totalCostValue = items.sumOf { it.quantity * it.costPrice },
          )
        }.sortedByDescending { it.totalUnits }

        InventoryMetrics(
          totalSkus = parts.size,
          totalUnits = parts.sumOf { it.quantity },
          lowStockCount = parts.count { it.isLowStock },
          outOfStockCount = parts.count { it.isOutOfStock },
          totalCostValue = parts.sumOf { it.quantity * it.costPrice },
          totalSaleValue = parts.sumOf { it.quantity * it.salePrice },
          urgentParts = urgent,
          categoryBreakdown = breakdown,
        )
      }
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = InventoryMetrics(),
    )

  fun onSearchQueryChange(query: String) {
    _searchQuery.value = query
  }

  fun onSelectCategory(category: PartCategory?) {
    _selectedCategory.value = if (_selectedCategory.value == category) null else category
  }

  fun onSelectBrand(brand: String?) {
    _selectedBrand.value = if (_selectedBrand.value.equals(brand, ignoreCase = true)) null else brand
  }

  fun onSelectStockStatusFilter(filter: StockStatusFilter) {
    _stockStatusFilter.value = filter
  }

  fun onSelectMovementFilter(filter: MovementFilter) {
    _movementFilter.value = filter
  }

  fun addBrand(
    rawName: String,
    onSuccess: (String) -> Unit = {},
  ) {
    val cleanName = rawName.trim()
    if (cleanName.isEmpty()) return
    val existing = availableBrands.value.firstOrNull { it.equals(cleanName, ignoreCase = true) }
    if (existing != null) {
      _events.trySend("A marca \"$existing\" já está cadastrada.")
      onSuccess(existing)
      return
    }
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.addBrand(currentUserId, cleanName)
      _isSubmitting.value = false
      result.onSuccess { savedName ->
        _events.trySend("Marca \"$savedName\" adicionada.")
        onSuccess(savedName)
      }.onFailure { err ->
        _events.trySend(err.localizedMessage ?: "Não foi possível adicionar a marca.")
      }
    }
  }

  fun deleteCustomBrand(brand: CustomBrand) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.deleteBrand(currentUserId, brand.id)
      _isSubmitting.value = false
      result.onSuccess {
        if (_selectedBrand.value.equals(brand.name, ignoreCase = true)) {
          _selectedBrand.value = null
        }
        _events.trySend("Marca \"${brand.name}\" removida.")
      }.onFailure { err ->
        _events.trySend(err.localizedMessage ?: "Não foi possível remover a marca.")
      }
    }
  }

  fun savePart(
    editingPart: CellPart?,
    input: PartFormInput,
    onSuccess: () -> Unit,
  ) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = if (editingPart == null) {
        repository.addPart(currentUserId, input).map { Unit }
      } else {
        repository.updatePart(currentUserId, editingPart, input)
      }
      if (result.isSuccess) {
        val typedBrand = input.brand.trim()
        val alreadyListed = availableBrands.value.any { it.equals(typedBrand, ignoreCase = true) }
        if (typedBrand.isNotEmpty() && !alreadyListed) {
          repository.addBrand(currentUserId, typedBrand)
        }
      }
      _isSubmitting.value = false
      result.onSuccess {
        _events.trySend(
          if (editingPart == null) "Peça cadastrada no estoque." else "Peça atualizada com sucesso."
        )
        onSuccess()
      }.onFailure { err ->
        _events.trySend(err.localizedMessage ?: "Não foi possível salvar a peça.")
      }
    }
  }

  fun quickAdjustStock(part: CellPart, delta: Long) {
    if (delta == 0L) return
    viewModelScope.launch {
      val type = if (delta > 0L) MovementType.IN else MovementType.OUT
      val amount = kotlin.math.abs(delta)
      val reason = if (delta > 0L) "Entrada rápida (+$amount)" else "Saída rápida (-$amount)"
      repository.recordMovement(
        userId = currentUserId,
        part = part,
        type = type,
        amountOrTarget = amount,
        reason = reason,
      ).onFailure { err ->
        _events.trySend(err.localizedMessage ?: "Não foi possível atualizar o estoque.")
      }
    }
  }

  fun registerMovement(
    part: CellPart,
    type: MovementType,
    amountOrTarget: Long,
    reason: String,
    onSuccess: () -> Unit,
  ) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.recordMovement(
        userId = currentUserId,
        part = part,
        type = type,
        amountOrTarget = amountOrTarget,
        reason = reason,
      )
      _isSubmitting.value = false
      result.onSuccess {
        _events.trySend("Movimentação registrada.")
        onSuccess()
      }.onFailure { err ->
        _events.trySend(err.localizedMessage ?: "Erro ao registrar movimentação.")
      }
    }
  }

  fun deletePart(part: CellPart, onSuccess: () -> Unit = {}) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.deletePart(currentUserId, part.id)
      _isSubmitting.value = false
      result.onSuccess {
        _events.trySend("Peça removida do estoque.")
        onSuccess()
      }.onFailure { err ->
        _events.trySend(err.localizedMessage ?: "Não foi possível remover a peça.")
      }
    }
  }

  private companion object {
    const val TAG = "InventoryVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
