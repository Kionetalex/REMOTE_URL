package com.example.base_bread

import android.Manifest
import android.content.Context
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.example.base_bread.core.common.CurrencyDefaults
import com.example.base_bread.data.local.entity.ProductEntity
import com.example.base_bread.data.local.model.ProductSupplierOfferRow
import com.example.base_bread.feature.product.vm.BarcodeMovementKind
import com.example.base_bread.feature.product.vm.BarcodeStockUi
import com.example.base_bread.feature.product.vm.ContinuousScanLine
import com.example.base_bread.feature.product.vm.ProductListViewModel
import com.example.base_bread.ui.theme.Base_BreadTheme
import com.example.base_bread.ui.theme.JuiceBodyBackground
import com.example.base_bread.ui.theme.JuiceHeaderRose
import com.example.base_bread.ui.theme.JuiceSearchField
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import coil.compose.AsyncImage
import dagger.hilt.android.AndroidEntryPoint
import kotlin.math.abs
import java.io.File
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: ProductListViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Base_BreadTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ProductListScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun ProductListScreen(
    viewModel: ProductListViewModel,
    modifier: Modifier = Modifier
) {
    val products by viewModel.productList.collectAsState()
    val query by viewModel.queryState.collectAsState()
    val topMonthly by viewModel.topMonthly.collectAsState()
    val monthlyComparison by viewModel.monthlyComparison.collectAsState()
    val usingFallback by viewModel.usingLocalComparisonFallback.collectAsState()
    val lastRemoteSyncEpochMs by viewModel.lastRemoteSyncEpochMs.collectAsState()
    val brandFilter by viewModel.brandState.collectAsState()
    val categoryFilter by viewModel.categoryState.collectAsState()
    val lowStockCount by viewModel.lowStockCount.collectAsState()
    val availableBrands by viewModel.availableBrands.collectAsState()
    val availableCategories by viewModel.availableCategories.collectAsState()
    val continuousEndsAt by viewModel.continuousSessionEndsAtMs.collectAsState()
    val continuousRemaining by viewModel.continuousRemainingSeconds.collectAsState()
    val continuousLines by viewModel.continuousScanLines.collectAsState()
    val continuousDurationDraft by viewModel.continuousSessionDurationDraft.collectAsState()
    val continuousBatchMessage by viewModel.continuousBatchMessage.collectAsState()
    val operationMessage by viewModel.operationMessage.collectAsState()
    var showProductForm by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var sellTarget by remember { mutableStateOf<ProductEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<ProductEntity?>(null) }
    var showScanHelp by remember { mutableStateOf(false) }
    val costDialogProductId by viewModel.costDialogProductId.collectAsState()
    val supplierOffers by viewModel.supplierOffersForDialog.collectAsState()
    val barcodeStockUi by viewModel.barcodeStockUi.collectAsState()
    val barcodeScanError by viewModel.barcodeScanError.collectAsState()
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val scanWindowOpen = continuousEndsAt != null && (continuousRemaining ?: 0) > 0
    var gunFocusTrigger by remember { mutableStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(JuiceBodyBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(JuiceHeaderRose)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Base Bread",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF3D2A28)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::onQueryChange,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text("Buscar producto, SKU o código") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = JuiceSearchField,
                        unfocusedContainerColor = JuiceSearchField,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    )
                )
                IconButton(
                    onClick = { showScanHelp = true },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(JuiceSearchField)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = "Ayuda escáner"
                    )
                }
                IconButton(
                    onClick = {
                        activity?.let { act ->
                            launchBarcodeScan(act) { raw -> viewModel.onBarcodeScanned(raw) }
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(JuiceSearchField)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Escanear una vez")
                }
            }
            BarcodeGunCaptureField(
                modifier = Modifier.fillMaxWidth(),
                focusTrigger = gunFocusTrigger,
                onSubmit = viewModel::onBarcodeScanned
            )
            if (availableCategories.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableCategories.take(12).forEach { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = {
                                if (categoryFilter == cat) {
                                    viewModel.onCategoryChange(null)
                                } else {
                                    viewModel.onCategoryChange(cat)
                                }
                            },
                            label = { Text(cat, maxLines = 1) }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = brandFilter ?: "",
                    onValueChange = { viewModel.onBrandChange(it) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("Marca") },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = JuiceSearchField,
                        unfocusedContainerColor = JuiceSearchField
                    )
                )
                OutlinedTextField(
                    value = continuousDurationDraft,
                    onValueChange = viewModel::onContinuousScanDurationDraftChange,
                    modifier = Modifier.width(100.dp),
                    enabled = !scanWindowOpen,
                    singleLine = true,
                    label = { Text("Seg") },
                    supportingText = { Text("sesión", style = MaterialTheme.typography.labelSmall) },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = JuiceSearchField,
                        unfocusedContainerColor = JuiceSearchField
                    )
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        editingProduct = null
                        showProductForm = true
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.AddShoppingCart, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Nuevo")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        activity?.let { act ->
                            val loopId = viewModel.startContinuousScanSession()
                            runContinuousBarcodeScanLoop(act, viewModel, loopId)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = activity != null,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Continuo cámara")
                }
                FilledTonalButton(
                    onClick = {
                        viewModel.startContinuousScanSession()
                        gunFocusTrigger++
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Continuo pistola")
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            operationMessage?.let { msg ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(msg, modifier = Modifier.weight(1f))
                        TextButton(onClick = { viewModel.dismissOperationMessage() }) {
                            Text("OK")
                        }
                    }
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (lowStockCount > 0) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Text(
                                text = "Alerta: $lowStockCount productos con stock bajo",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }

                if (continuousEndsAt != null || continuousLines.isNotEmpty()) {
                    item {
                        ContinuousScanSessionCard(
                            remainingSeconds = continuousRemaining,
                            lines = continuousLines,
                            sessionStillAcceptingScans = scanWindowOpen,
                            onQuantityChange = viewModel::updateContinuousLineQuantity,
                            onRemoveLine = viewModel::removeContinuousScanLine,
                            onApplySales = viewModel::applyContinuousSessionAsSales,
                            onApplyStockIn = viewModel::applyContinuousSessionAsStockIn,
                            onClose = { viewModel.endContinuousScanSession() }
                        )
                    }
                }

                if (topMonthly.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Top vendidos del mes", style = MaterialTheme.typography.titleMedium)
                                topMonthly.forEachIndexed { index, item ->
                                    Text("${index + 1}. ${item.productName} (${item.totalSold})")
                                }
                            }
                        }
                    }
                }

                if (monthlyComparison.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    if (usingFallback) {
                                        "Comparativo mensual local (fallback)"
                                    } else {
                                        "Comparativo mensual remoto (RPC)"
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = lastRemoteSyncEpochMs?.let(::formatSyncTimestamp)
                                        ?: "Ultima sincronizacion remota: pendiente"
                                )
                                MonthlyUnitsBars(monthlyComparison.map { it.totalUnits })
                            }
                        }
                    }
                }

                items(products, key = { it.id }) { product ->
                    ProductCardJuiceStyle(
                        product = product,
                        onEdit = {
                            editingProduct = product
                            showProductForm = true
                        },
                        onSell = { sellTarget = product },
                        onDelete = { deleteTarget = product },
                        onSuppliers = { viewModel.openSupplierCostDialog(product.id) }
                    )
                }
            }
        }
    }

    if (showScanHelp) {
        AlertDialog(
            onDismissRequest = { showScanHelp = false },
            title = { Text("Escaneo continuo") },
            text = {
                Text(
                    "Cámara: el lector de Google se puede abrir una y otra vez durante los segundos que configures (5–600). " +
                        "Pistola USB/Bluetooth HID: enfoca el campo \"Pistola láser\", escanea; al final suele llegar Intro o Tab y se envía el código. " +
                        "Para pistola usa \"Continuo pistola\" (sin reabrir cámara); para cámara usa \"Continuo cámara\"."
                )
            },
            confirmButton = {
                TextButton(onClick = { showScanHelp = false }) { Text("Entendido") }
            }
        )
    }

    continuousBatchMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissContinuousScanMessage() },
            title = { Text("Lista de escaneo") },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissContinuousScanMessage() }) { Text("Aceptar") }
            }
        )
    }

    if (showProductForm) {
        val purchaseOffersFlow = remember(editingProduct?.id) {
            editingProduct?.let { viewModel.purchaseOffersFor(it.id) } ?: flowOf(emptyList())
        }
        ProductFormDialog(
            initialProduct = editingProduct,
            purchaseOffersFlow = purchaseOffersFlow,
            onDismiss = {
                showProductForm = false
                editingProduct = null
            },
            onScanBarcode = {
                activity?.let { act ->
                    launchBarcodeScan(act) { raw -> it(raw) }
                }
            },
            onSave = { draft ->
                viewModel.saveProduct(
                    existing = editingProduct,
                    name = draft.name,
                    brand = draft.brand,
                    category = draft.category,
                    sku = draft.sku,
                    barcode = draft.barcode,
                    stockCurrent = draft.stockCurrent,
                    stockMin = draft.stockMin,
                    salePrice = draft.salePrice,
                    newPhotoAbsolutePath = draft.newPhotoAbsolutePath,
                    purchasePrice = draft.purchasePrice,
                    purchaseSupplier = draft.purchaseSupplier,
                    purchaseCurrency = draft.purchaseCurrency
                )
                showProductForm = false
                editingProduct = null
            }
        )
    }

    sellTarget?.let { p ->
        QuickSellDialog(
            product = p,
            onDismiss = { sellTarget = null },
            onConfirm = { qty ->
                viewModel.sellProduct(p.id, qty)
                sellTarget = null
            }
        )
    }

    deleteTarget?.let { p ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Eliminar producto") },
            text = { Text("¿Eliminar \"${p.name}\"? Se ocultará del inventario (borrado suave).") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.softDeleteProduct(p.id)
                        deleteTarget = null
                    }
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") }
            }
        )
    }

    when (val ui = barcodeStockUi) {
        is BarcodeStockUi.NotFound -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissBarcodeStockDialog() },
                title = { Text("Producto no encontrado") },
                text = { Text("No hay producto con código: ${ui.code}") },
                confirmButton = {
                    TextButton(onClick = { viewModel.dismissBarcodeStockDialog() }) {
                        Text("Aceptar")
                    }
                }
            )
        }
        is BarcodeStockUi.Found -> {
            BarcodeFoundStockDialog(
                product = ui.product,
                scannedCode = ui.scannedCode,
                errorMessage = barcodeScanError,
                onDismiss = { viewModel.dismissBarcodeStockDialog() },
                onClearError = { viewModel.clearBarcodeScanError() },
                onConfirm = { qty, kind -> viewModel.confirmBarcodeMovement(qty, kind) }
            )
        }
        BarcodeStockUi.Hidden -> Unit
    }

    val dialogProductId = costDialogProductId
    if (dialogProductId != null) {
        val dialogName = products.firstOrNull { it.id == dialogProductId }?.name.orEmpty()
        ManageSupplierCostsDialog(
            productId = dialogProductId,
            productName = dialogName,
            offers = supplierOffers,
            onDismiss = { viewModel.closeSupplierCostDialog() },
            onAdd = { supplierName, price, currency ->
                viewModel.addSupplierPurchasePrice(dialogProductId, supplierName, price, currency)
            }
        )
    }
}

@Composable
private fun BarcodeGunCaptureField(
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusTrigger: Int = 0
) {
    var buffer by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(focusTrigger) {
        if (focusTrigger <= 0) return@LaunchedEffect
        delay(120)
        runCatching { focusRequester.requestFocus() }
    }

    fun submitBuffered(): Boolean {
        val code = buffer.trim()
        if (code.isEmpty()) return false
        onSubmit(code)
        buffer = ""
        return true
    }

    OutlinedTextField(
        value = buffer,
        onValueChange = { buffer = it },
        modifier = modifier
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val isEnterLike = ev.key == Key.Enter || ev.key == Key.NumPadEnter
                val isTabSuffix = ev.key == Key.Tab && buffer.trim().isNotEmpty()
                if (!isEnterLike && !isTabSuffix) return@onPreviewKeyEvent false
                submitBuffered()
            },
        shape = RoundedCornerShape(16.dp),
        singleLine = true,
        label = { Text("Pistola láser / lector HID") },
        placeholder = { Text("Toca aquí · Enter o Tab al final") },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = JuiceSearchField,
            unfocusedContainerColor = JuiceSearchField
        )
    )
}

/**
 * Encadena lecturas del escáner de Play Services mientras [ProductListViewModel.shouldContinueBarcodeScanLoop] sea true.
 * Entre lecturas el overlay puede cerrarse; se vuelve a abrir automáticamente.
 */
private fun runContinuousBarcodeScanLoop(
    activity: ComponentActivity,
    viewModel: ProductListViewModel,
    loopId: Int
) {
    val handler = Handler(Looper.getMainLooper())
    val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
        .build()
    val client = GmsBarcodeScanning.getClient(activity, options)

    fun scheduleNext() {
        if (!viewModel.shouldContinueBarcodeScanLoop(loopId)) return
        client.startScan()
            .addOnSuccessListener { barcode ->
                barcode.rawValue?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
                    viewModel.onBarcodeScanned(raw)
                }
                handler.post { scheduleNext() }
            }
            .addOnCanceledListener {
                handler.post {
                    if (viewModel.shouldContinueBarcodeScanLoop(loopId)) scheduleNext()
                }
            }
            .addOnFailureListener {
                handler.post {
                    if (viewModel.shouldContinueBarcodeScanLoop(loopId)) scheduleNext()
                }
            }
    }

    handler.post { scheduleNext() }
}

private fun launchBarcodeScan(activity: ComponentActivity, onRaw: (String) -> Unit) {
    val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
        .build()
    GmsBarcodeScanning.getClient(activity, options)
        .startScan()
        .addOnSuccessListener { barcode ->
            barcode.rawValue?.let(onRaw)
        }
}

@Composable
private fun BarcodeFoundStockDialog(
    product: ProductEntity,
    scannedCode: String,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onClearError: () -> Unit,
    onConfirm: (Int, BarcodeMovementKind) -> Unit
) {
    var quantityText by remember(product.id, scannedCode) { mutableStateOf("1") }
    var movementKind by remember(product.id, scannedCode) {
        mutableStateOf(BarcodeMovementKind.ENTRADA_INVENTARIO)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Movimiento por código de barras") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Código leído: $scannedCode")
                Text("Nombre: ${product.name}")
                Text("Marca: ${product.brand}")
                Text("Categoría: ${product.category}")
                Text("SKU: ${product.sku}")
                Text("Código de barras guardado: ${product.barcode ?: "—"}")
                Text("Stock actual: ${product.stockCurrent} | Mínimo: ${product.stockMin}")
                Text("Precio venta: ${CurrencyDefaults.formatAmount(product.salePrice)}")
                Text("Cantidad vendida (histórico): ${product.qtySold}")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = movementKind == BarcodeMovementKind.ENTRADA_INVENTARIO,
                        onClick = {
                            movementKind = BarcodeMovementKind.ENTRADA_INVENTARIO
                            onClearError()
                        },
                        label = { Text("Entrada inventario") }
                    )
                    FilterChip(
                        selected = movementKind == BarcodeMovementKind.VENTA,
                        onClick = {
                            movementKind = BarcodeMovementKind.VENTA
                            onClearError()
                        },
                        label = { Text("Venta") }
                    )
                }
                if (errorMessage != null) {
                    Text(text = errorMessage, color = MaterialTheme.colorScheme.error)
                }
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it.filter { ch -> ch.isDigit() } },
                    label = {
                        Text(
                            if (movementKind == BarcodeMovementKind.VENTA) {
                                "Cantidad a vender"
                            } else {
                                "Cantidad a ingresar al stock"
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val q = quantityText.toIntOrNull() ?: 0
                    if (q > 0) onConfirm(q, movementKind)
                }
            ) {
                Text(
                    if (movementKind == BarcodeMovementKind.VENTA) {
                        "Registrar venta"
                    } else {
                        "Confirmar ingreso"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

private fun formatSyncTimestamp(epochMs: Long): String {
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
    val syncInstant = Instant.ofEpochMilli(epochMs)
    val value = syncInstant.atZone(ZoneId.systemDefault()).format(formatter)
    val relative = formatRelativeTime(syncInstant)
    return "Ultima sincronizacion remota: $value ($relative)"
}

private fun formatRelativeTime(syncInstant: Instant): String {
    val now = Instant.now()
    val elapsed = Duration.between(syncInstant, now)
    val minutes = elapsed.toMinutes()
    val hours = elapsed.toHours()
    val days = elapsed.toDays()

    return when {
        minutes < 1 -> "hace unos segundos"
        minutes < 60 -> "hace $minutes min"
        hours < 24 -> "hace $hours h"
        else -> "hace $days d"
    }
}

@Composable
private fun ManageSupplierCostsDialog(
    productId: String,
    productName: String,
    offers: List<ProductSupplierOfferRow>,
    onDismiss: () -> Unit,
    onAdd: (supplierName: String, purchasePrice: Double, currency: String) -> Unit
) {
    var supplierName by remember(productId) { mutableStateOf("") }
    var purchasePrice by remember(productId) { mutableStateOf("") }
    var currency by remember(productId) { mutableStateOf(CurrencyDefaults.CODE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Proveedores y costos")
                Text(
                    text = productName.ifBlank { "Producto" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FormSection(
                    title = "Ofertas registradas",
                    subtitle = "Precios de compra por proveedor"
                ) {
                    if (offers.isEmpty()) {
                        Text(
                            "Sin proveedores registrados aún.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        offers.forEach { row ->
                            val priceLabel = if (CurrencyDefaults.normalize(row.currency) == CurrencyDefaults.CODE) {
                                CurrencyDefaults.formatAmount(row.purchasePrice)
                            } else {
                                "${row.purchasePrice} ${row.currency}"
                            }
                            Text(
                                "${row.supplierName}: $priceLabel",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                FormSection(
                    title = "Nueva oferta",
                    subtitle = "Agrega o actualiza un proveedor"
                ) {
                    FormTextField(
                        value = supplierName,
                        onValueChange = { supplierName = it },
                        label = "Nombre proveedor"
                    )
                    FormTextField(
                        value = purchasePrice,
                        onValueChange = { purchasePrice = it },
                        label = "Precio de compra",
                        prefix = {
                            Text(
                                "${CurrencyDefaults.SYMBOL} ",
                                fontWeight = FontWeight.Medium
                            )
                        }
                    )
                    FormTextField(
                        value = currency,
                        onValueChange = { currency = it.uppercase(Locale.getDefault()) },
                        label = "Moneda",
                        supportingText = "Por defecto: ${CurrencyDefaults.DISPLAY_NAME} (${CurrencyDefaults.CODE})"
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = purchasePrice.toDoubleOrNull() ?: return@Button
                    if (supplierName.isNotBlank() && price >= 0) {
                        onAdd(
                            supplierName.trim(),
                            price,
                            CurrencyDefaults.normalize(currency)
                        )
                        supplierName = ""
                        purchasePrice = ""
                    }
                }
            ) {
                Text("Agregar / actualizar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
private fun ProductCardJuiceStyle(
    product: ProductEntity,
    onEdit: () -> Unit,
    onSell: () -> Unit,
    onDelete: () -> Unit,
    onSuppliers: () -> Unit
) {
    val lowStock = product.stockCurrent <= product.stockMin
    val pastel = remember(product.id) {
        val opts = listOf(
            Color(0xFFFFF0EE),
            Color(0xFFFFF6E8),
            Color(0xFFF2ECFF),
            Color(0xFFE8F7FF)
        )
        opts[abs(product.id.hashCode()) % opts.size]
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = pastel)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    product.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "${product.brand} · ${product.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = CurrencyDefaults.formatAmount(product.salePrice),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Stock ${product.stockCurrent} / mín ${product.stockMin}",
                    color = if (lowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "SKU ${product.sku}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    TextButton(onClick = onEdit) {
                        Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Editar")
                    }
                    TextButton(onClick = onSell) {
                        Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Vender")
                    }
                    TextButton(onClick = onDelete) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Eliminar")
                    }
                    TextButton(onClick = onSuppliers) {
                        Text("Prov.")
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val imgModel = imageModelForProductPhoto(product.imageUrl)
                if (imgModel != null) {
                    AsyncImage(
                        model = imgModel,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = product.name.take(1).uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinuousScanSessionCard(
    remainingSeconds: Int?,
    lines: List<ContinuousScanLine>,
    sessionStillAcceptingScans: Boolean,
    onQuantityChange: (rowId: String, quantity: Int) -> Unit,
    onRemoveLine: (String) -> Unit,
    onApplySales: () -> Unit,
    onApplyStockIn: () -> Unit,
    onClose: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = buildString {
                    append("Sesión de escaneo")
                    remainingSeconds?.let { append(" · restan ${it}s") }
                    if (!sessionStillAcceptingScans) append(" · listo para aplicar")
                },
                style = MaterialTheme.typography.titleMedium
            )
            if (lines.isEmpty()) {
                Text(
                    "Leyendo… agrega items con la cámara (se reabrirá solo mientras hay tiempo).",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                lines.forEachIndexed { index, line ->
                    if (index > 0) {
                        Divider(modifier = Modifier.padding(vertical = 4.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (line.product != null) {
                                Text(line.product.name, fontWeight = FontWeight.SemiBold)
                                Text("Código: ${line.scannedCode}", style = MaterialTheme.typography.bodySmall)
                            } else {
                                Text("Sin producto", color = MaterialTheme.colorScheme.error)
                                Text(line.scannedCode, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        OutlinedTextField(
                            value = line.quantity.toString(),
                            onValueChange = { nv ->
                                val digitsOnly = nv.filter { it.isDigit() }
                                val q = digitsOnly.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                onQuantityChange(line.rowId, q)
                            },
                            modifier = Modifier.width(80.dp),
                            singleLine = true,
                            label = { Text("Uds.") }
                        )
                        IconButton(onClick = { onRemoveLine(line.rowId) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Quitar línea")
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onApplySales, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                    Text("Aplicar ventas")
                }
                FilledTonalButton(onClick = onApplyStockIn, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                    Text("Entradas stock")
                }
            }
            TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) {
                Text("Cerrar lista sin aplicar")
            }
        }
    }
}

@Composable
private fun QuickSellDialog(
    product: ProductEntity,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var qtyText by remember(product.id) { mutableStateOf("1") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Vender ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Precio actual: ${CurrencyDefaults.formatAmount(product.salePrice)}")
                Text("Stock: ${product.stockCurrent}")
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Cantidad") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val q = qtyText.toIntOrNull() ?: 0
                if (q > 0) onConfirm(q)
            }) { Text("Confirmar venta") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

private val formFieldShape = RoundedCornerShape(14.dp)

@Composable
private fun FormSection(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    prefix: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        supportingText = supportingText?.let { { Text(it) } },
        prefix = prefix,
        singleLine = singleLine,
        shape = formFieldShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = modifier.fillMaxWidth()
    )
}

//@Composable
private data class ProductFormDraft(
    val name: String,
    val brand: String,
    val category: String,
    val sku: String,
    val barcode: String?,
    val stockCurrent: Int,
    val stockMin: Int,
    val salePrice: Double,
    val newPhotoAbsolutePath: String?,
    val purchasePrice: Double?,
    val purchaseSupplier: String?,
    val purchaseCurrency: String
)

private fun createProductPhotoCaptureTarget(context: Context): Pair<File, Uri> {
    val dir = File(context.filesDir, "product_photos").apply { mkdirs() }
    val file = File(dir, "${UUID.randomUUID()}.jpg")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return file to uri
}

private fun imageModelForProductPhoto(urlOrPath: String?): Any? {
    if (urlOrPath.isNullOrBlank()) return null
    return when {
        urlOrPath.startsWith("http://") || urlOrPath.startsWith("https://") -> urlOrPath
        File(urlOrPath).isFile -> File(urlOrPath)
        else -> urlOrPath
    }
}

@Composable
private fun ProductFormDialog(
    initialProduct: ProductEntity?,
    purchaseOffersFlow: Flow<List<ProductSupplierOfferRow>>,
    onDismiss: () -> Unit,
    onScanBarcode: ((String) -> Unit) -> Unit,
    onSave: (ProductFormDraft) -> Unit
) {
    val p = initialProduct
    val context = LocalContext.current
    val offers by produceState<List<ProductSupplierOfferRow>>(
        initialValue = emptyList(),
        key1 = p?.id
    ) {
        purchaseOffersFlow.collect { value = it }
    }
    var name by remember(p?.id) { mutableStateOf(p?.name ?: "") }
    var brand by remember(p?.id) { mutableStateOf(p?.brand ?: "") }
    var category by remember(p?.id) { mutableStateOf(p?.category ?: "") }
    var sku by remember(p?.id) { mutableStateOf(p?.sku ?: "") }
    var barcode by remember(p?.id) { mutableStateOf(p?.barcode ?: "") }
    var stockCurrent by remember(p?.id) { mutableStateOf(p?.stockCurrent?.toString() ?: "0") }
    var stockMin by remember(p?.id) { mutableStateOf(p?.stockMin?.toString() ?: "0") }
    var salePriceText by remember(p?.id) {
        mutableStateOf(
            p?.let { String.format(Locale.getDefault(), "%.2f", it.salePrice) } ?: "0.00"
        )
    }
    var purchasePriceText by remember(p?.id) { mutableStateOf("") }
    var purchaseSupplierText by remember(p?.id) { mutableStateOf("") }
    var purchaseCurrencyText by remember(p?.id) { mutableStateOf(CurrencyDefaults.CODE) }
    var newPhotoAbsolutePath by remember(p?.id) { mutableStateOf<String?>(null) }
    var cameraCapturePending by remember { mutableStateOf<Pair<File, Uri>?>(null) }

    LaunchedEffect(p?.id, offers) {
        if (p == null || offers.isEmpty()) return@LaunchedEffect
        if (purchasePriceText.isNotBlank() || purchaseSupplierText.isNotBlank()) return@LaunchedEffect
        val primary = offers.minByOrNull { it.purchasePrice } ?: offers.first()
        purchasePriceText = String.format(Locale.getDefault(), "%.2f", primary.purchasePrice)
        purchaseSupplierText = primary.supplierName
        purchaseCurrencyText = primary.currency.ifBlank { CurrencyDefaults.CODE }.let(CurrencyDefaults::normalize)
    }

    val takePictureLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            val target = cameraCapturePending
            cameraCapturePending = null
            if (success && target != null) {
                newPhotoAbsolutePath = target.first.absolutePath
            }
        }

    val cameraPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val target = cameraCapturePending ?: return@rememberLauncherForActivityResult
            if (granted) {
                takePictureLauncher.launch(target.second)
            } else {
                cameraCapturePending = null
            }
        }

    val scroll = rememberScrollState()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(if (p != null) "Actualizar producto" else "Nuevo producto")
                Text(
                    text = if (p != null) "Modifica los datos del catálogo" else "Completa la ficha para agregar al inventario",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FormSection(
                    title = "Imagen",
                    subtitle = "Opcional — ayuda a identificar el producto"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            val model = imageModelForProductPhoto(
                                newPhotoAbsolutePath ?: p?.imageUrl
                            )
                            if (model != null) {
                                AsyncImage(
                                    model = model,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    Icons.Default.PhotoCamera,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    val (file, uri) = createProductPhotoCaptureTarget(context)
                                    cameraCapturePending = file to uri
                                    when {
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED -> {
                                            takePictureLauncher.launch(uri)
                                        }
                                        else -> cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                }
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tomar foto")
                            }
                            if (newPhotoAbsolutePath != null) {
                                TextButton(onClick = { newPhotoAbsolutePath = null }) {
                                    Text("Descartar foto")
                                }
                            }
                        }
                    }
                }

                FormSection(
                    title = "Datos generales",
                    subtitle = "Información básica del producto"
                ) {
                    FormTextField(value = name, onValueChange = { name = it }, label = "Nombre")
                    FormTextField(value = brand, onValueChange = { brand = it }, label = "Marca")
                    FormTextField(value = category, onValueChange = { category = it }, label = "Categoría")
                    FormTextField(value = sku, onValueChange = { sku = it }, label = "SKU")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FormTextField(
                            value = barcode,
                            onValueChange = { barcode = it },
                            label = "Código de barras",
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                onScanBarcode { scanned ->
                                    barcode = scanned
                                }
                            },
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Escanear")
                        }
                    }
                }

                FormSection(
                    title = "Inventario",
                    subtitle = "Control de existencias"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FormTextField(
                            value = stockCurrent,
                            onValueChange = { stockCurrent = it.filter { ch -> ch.isDigit() || ch == '-' } },
                            label = "Stock actual",
                            modifier = Modifier.weight(1f)
                        )
                        FormTextField(
                            value = stockMin,
                            onValueChange = { stockMin = it.filter { ch -> ch.isDigit() } },
                            label = "Stock mínimo",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                FormSection(
                    title = "Precios",
                    subtitle = "Venta al público y costo de compra"
                ) {
                    FormTextField(
                        value = salePriceText,
                        onValueChange = { salePriceText = it },
                        label = "Precio de venta",
                        prefix = {
                            Text("${CurrencyDefaults.SYMBOL} ", fontWeight = FontWeight.SemiBold)
                        }
                    )
                    FormTextField(
                        value = purchasePriceText,
                        onValueChange = { purchasePriceText = it },
                        label = "Precio de compra (opcional)",
                        supportingText = "Si lo dejas vacío no se actualiza la oferta de proveedor",
                        prefix = {
                            Text("${CurrencyDefaults.SYMBOL} ", fontWeight = FontWeight.Medium)
                        }
                    )
                    FormTextField(
                        value = purchaseSupplierText,
                        onValueChange = { purchaseSupplierText = it },
                        label = "Proveedor",
                        supportingText = "Si está vacío se usa \"Por defecto\""
                    )
                    FormTextField(
                        value = purchaseCurrencyText,
                        onValueChange = { purchaseCurrencyText = it.uppercase(Locale.getDefault()) },
                        label = "Moneda",
                        supportingText = "Por defecto: ${CurrencyDefaults.DISPLAY_NAME} (${CurrencyDefaults.CODE})"
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedStockCurrent = stockCurrent.toIntOrNull() ?: 0
                    val parsedStockMin = stockMin.toIntOrNull() ?: 0
                    val parsedSale = salePriceText.toDoubleOrNull() ?: 0.0
                    val purchaseParsed = purchasePriceText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    if (name.isNotBlank() && brand.isNotBlank() && category.isNotBlank() && sku.isNotBlank()) {
                        onSave(
                            ProductFormDraft(
                                name = name,
                                brand = brand,
                                category = category,
                                sku = sku,
                                barcode = barcode.ifBlank { null },
                                stockCurrent = parsedStockCurrent,
                                stockMin = parsedStockMin,
                                salePrice = parsedSale,
                                newPhotoAbsolutePath = newPhotoAbsolutePath,
                                purchasePrice = purchaseParsed,
                                purchaseSupplier = purchaseSupplierText.trim().ifBlank { null },
                                purchaseCurrency = CurrencyDefaults.normalize(purchaseCurrencyText)
                            )
                        )
                    }
                }
            ) {
                Text(if (p != null) "Actualizar" else "Guardar producto")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun MonthlyUnitsBars(values: List<Int>) {
    val maxValue = values.maxOrNull()?.coerceAtLeast(1) ?: 1
    val barColor = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        values.forEach { value ->
            val fraction = value.toFloat() / maxValue.toFloat()
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .width(12.dp)
                        .height((80 * fraction).dp.coerceAtLeast(2.dp))
                ) {
                    drawRect(color = barColor)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    Base_BreadTheme {
        Text("Vista previa disponible solo en runtime con ViewModel")
    }
}