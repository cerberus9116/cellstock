package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.firestore.InventoryRepository
import com.example.data.model.CellPart
import com.example.data.model.MovementType
import com.example.ui.components.AddBrandDialog
import com.example.ui.components.MovementDialog
import com.example.ui.components.PartDetailModalSheet
import com.example.ui.components.PartFormModalSheet
import com.example.ui.viewmodel.InventoryTab
import com.example.ui.viewmodel.InventoryViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = {})
  } else {
    key(user.uid) {
      AuthenticatedCellStockShell(user = user)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedCellStockShell(user: FirebaseUser) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val viewModel: InventoryViewModel = viewModel(
    key = user.uid,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        val databaseId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        InventoryViewModel(InventoryRepository(db), user.uid)
      }
    },
  )

  val partsState by viewModel.partsState.collectAsStateWithLifecycle()
  val movementsState by viewModel.movementsState.collectAsStateWithLifecycle()
  val filteredParts by viewModel.filteredParts.collectAsStateWithLifecycle()
  val filteredMovements by viewModel.filteredMovements.collectAsStateWithLifecycle()
  val metrics by viewModel.metrics.collectAsStateWithLifecycle()

  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
  val availableBrands by viewModel.availableBrands.collectAsStateWithLifecycle()
  val customBrands by viewModel.customBrands.collectAsStateWithLifecycle()
  val selectedBrand by viewModel.selectedBrand.collectAsStateWithLifecycle()
  val stockStatusFilter by viewModel.stockStatusFilter.collectAsStateWithLifecycle()
  val movementFilter by viewModel.movementFilter.collectAsStateWithLifecycle()
  val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

  var currentTab by remember { mutableStateOf(InventoryTab.STOCK) }
  var showFormSheet by remember { mutableStateOf(false) }
  var showAddBrandDialog by remember { mutableStateOf(false) }
  var editingPart by remember { mutableStateOf<CellPart?>(null) }
  var detailPartId by remember { mutableStateOf<String?>(null) }
  var movementDialogState by remember { mutableStateOf<Pair<CellPart?, MovementType>?>(null) }

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  // Handle back button when not on home STOCK tab
  BackHandler(enabled = currentTab != InventoryTab.STOCK) {
    currentTab = InventoryTab.STOCK
  }

  val allParts = (partsState as? UiState.Success)?.data ?: emptyList()
  val selectedDetailPart = detailPartId?.let { id -> allParts.firstOrNull { it.id == id } }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (useNavRail) {
        NavigationRail(
          modifier = Modifier.fillMaxHeight(),
          header = {
            if (currentTab == InventoryTab.STOCK) {
              FloatingActionButton(
                onClick = {
                  editingPart = null
                  showFormSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                  .padding(top = 8.dp)
                  .testTag("add_part_fab"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.new_part))
              }
            }
          },
        ) {
          Spacer(modifier = Modifier.weight(1f))
          NavigationRailItem(
            selected = currentTab == InventoryTab.STOCK,
            onClick = { currentTab = InventoryTab.STOCK },
            icon = {
              Icon(
                if (currentTab == InventoryTab.STOCK) Icons.Filled.Inventory2
                else Icons.Outlined.Inventory2,
                contentDescription = stringResource(R.string.tab_stock),
              )
            },
            label = { Text(stringResource(R.string.tab_stock)) },
          )
          NavigationRailItem(
            selected = currentTab == InventoryTab.MOVEMENTS,
            onClick = { currentTab = InventoryTab.MOVEMENTS },
            icon = {
              Icon(
                if (currentTab == InventoryTab.MOVEMENTS) Icons.AutoMirrored.Filled.CompareArrows
                else Icons.AutoMirrored.Outlined.CompareArrows,
                contentDescription = stringResource(R.string.tab_movements),
              )
            },
            label = { Text(stringResource(R.string.tab_movements)) },
          )
          NavigationRailItem(
            selected = currentTab == InventoryTab.SUMMARY,
            onClick = { currentTab = InventoryTab.SUMMARY },
            icon = {
              Icon(
                if (currentTab == InventoryTab.SUMMARY) Icons.Filled.Analytics
                else Icons.Outlined.Analytics,
                contentDescription = stringResource(R.string.tab_summary),
              )
            },
            label = { Text(stringResource(R.string.tab_summary)) },
          )
          Spacer(modifier = Modifier.weight(1f))
        }
      }

      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
          TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
            ),
            title = {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.Memory,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                  )
                  Text(
                    text = when (currentTab) {
                      InventoryTab.STOCK -> "Controle de Peças"
                      InventoryTab.MOVEMENTS -> "Movimentações"
                      InventoryTab.SUMMARY -> "Resumo & Alertas"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            },
          )
        },
        bottomBar = {
          if (!useNavRail) {
            NavigationBar {
              NavigationBarItem(
                selected = currentTab == InventoryTab.STOCK,
                onClick = { currentTab = InventoryTab.STOCK },
                icon = {
                  Icon(
                    if (currentTab == InventoryTab.STOCK) Icons.Filled.Inventory2
                    else Icons.Outlined.Inventory2,
                    contentDescription = stringResource(R.string.tab_stock),
                  )
                },
                label = { Text(stringResource(R.string.tab_stock)) },
                modifier = Modifier.testTag("nav_stock"),
              )
              NavigationBarItem(
                selected = currentTab == InventoryTab.MOVEMENTS,
                onClick = { currentTab = InventoryTab.MOVEMENTS },
                icon = {
                  Icon(
                    if (currentTab == InventoryTab.MOVEMENTS) Icons.AutoMirrored.Filled.CompareArrows
                    else Icons.AutoMirrored.Outlined.CompareArrows,
                    contentDescription = stringResource(R.string.tab_movements),
                  )
                },
                label = { Text(stringResource(R.string.tab_movements)) },
                modifier = Modifier.testTag("nav_movements"),
              )
              NavigationBarItem(
                selected = currentTab == InventoryTab.SUMMARY,
                onClick = { currentTab = InventoryTab.SUMMARY },
                icon = {
                  Icon(
                    if (currentTab == InventoryTab.SUMMARY) Icons.Filled.Analytics
                    else Icons.Outlined.Analytics,
                    contentDescription = stringResource(R.string.tab_summary),
                  )
                },
                label = { Text(stringResource(R.string.tab_summary)) },
                modifier = Modifier.testTag("nav_summary"),
              )
            }
          }
        },
        floatingActionButton = {
          if (!useNavRail && currentTab == InventoryTab.STOCK) {
            ExtendedFloatingActionButton(
              onClick = {
                editingPart = null
                showFormSheet = true
              },
              icon = { Icon(Icons.Filled.Add, contentDescription = null) },
              text = { Text(stringResource(R.string.new_part)) },
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.testTag("add_part_fab"),
            )
          }
        },
      ) { innerPadding ->
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          when (currentTab) {
            InventoryTab.STOCK -> InventoryScreen(
              partsState = partsState,
              filteredParts = filteredParts,
              metrics = metrics,
              searchQuery = searchQuery,
              selectedCategory = selectedCategory,
              availableBrands = availableBrands,
              selectedBrand = selectedBrand,
              stockStatusFilter = stockStatusFilter,
              onSearchQueryChange = viewModel::onSearchQueryChange,
              onSelectCategory = viewModel::onSelectCategory,
              onSelectBrand = viewModel::onSelectBrand,
              onSelectStatusFilter = viewModel::onSelectStockStatusFilter,
              onPartClick = { detailPartId = it.id },
              onQuickAdjust = viewModel::quickAdjustStock,
              onAddPartClick = {
                editingPart = null
                showFormSheet = true
              },
            )
            InventoryTab.MOVEMENTS -> MovementsScreen(
              movementsState = movementsState,
              filteredMovements = filteredMovements,
              selectedFilter = movementFilter,
              hasParts = allParts.isNotEmpty(),
              onSelectFilter = viewModel::onSelectMovementFilter,
              onRegisterMovementClick = {
                movementDialogState = Pair(null, MovementType.OUT)
              },
            )
            InventoryTab.SUMMARY -> SummaryScreen(
              user = user,
              metrics = metrics,
              availableBrands = availableBrands,
              customBrands = customBrands,
              onAddBrandClick = { showAddBrandDialog = true },
              onDeleteCustomBrand = viewModel::deleteCustomBrand,
              onRestockClick = { part ->
                movementDialogState = Pair(part, MovementType.IN)
              },
              onSignOutClick = {
                signOut(credentialManager = credentialManager, scope = scope)
              },
            )
          }
        }
      }
    }
  }

  if (showFormSheet) {
    PartFormModalSheet(
      editingPart = editingPart,
      availableBrands = availableBrands,
      isSubmitting = isSubmitting,
      onDismiss = { showFormSheet = false },
      onAddBrand = { rawName, onSaved ->
        viewModel.addBrand(rawName = rawName, onSuccess = onSaved)
      },
      onSubmit = { input ->
        viewModel.savePart(
          editingPart = editingPart,
          input = input,
          onSuccess = {
            showFormSheet = false
            editingPart = null
          },
        )
      },
    )
  }

  if (showAddBrandDialog) {
    AddBrandDialog(
      isSubmitting = isSubmitting,
      onDismiss = { showAddBrandDialog = false },
      onConfirm = { newBrandName ->
        viewModel.addBrand(rawName = newBrandName) {
          showAddBrandDialog = false
        }
      },
    )
  }

  if (selectedDetailPart != null) {
    PartDetailModalSheet(
      part = selectedDetailPart,
      isSubmitting = isSubmitting,
      onDismiss = { detailPartId = null },
      onQuickAdjust = { delta -> viewModel.quickAdjustStock(selectedDetailPart, delta) },
      onOpenMovementDialog = {
        detailPartId = null
        movementDialogState = Pair(selectedDetailPart, MovementType.OUT)
      },
      onEdit = {
        editingPart = selectedDetailPart
        detailPartId = null
        showFormSheet = true
      },
      onDelete = {
        viewModel.deletePart(selectedDetailPart) {
          detailPartId = null
        }
      },
    )
  }

  val movDialog = movementDialogState
  if (movDialog != null) {
    MovementDialog(
      parts = allParts,
      initialPart = movDialog.first,
      initialType = movDialog.second,
      isSubmitting = isSubmitting,
      onDismiss = { movementDialogState = null },
      onConfirm = { part, type, amountOrTarget, reason ->
        viewModel.registerMovement(
          part = part,
          type = type,
          amountOrTarget = amountOrTarget,
          reason = reason,
          onSuccess = { movementDialogState = null },
        )
      },
    )
  }
}
