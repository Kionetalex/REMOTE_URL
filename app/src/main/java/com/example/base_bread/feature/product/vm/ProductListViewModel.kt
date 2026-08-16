package com.example.base_bread.feature.product.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.base_bread.core.common.CurrencyDefaults
import com.example.base_bread.data.local.entity.ProductEntity
import com.example.base_bread.data.local.model.ProductSupplierOfferRow
import com.example.base_bread.data.local.model.TopSellingItem
import com.example.base_bread.domain.model.MonthlySalesPoint
import com.example.base_bread.domain.repository.ProductRepository
import com.example.base_bread.domain.repository.SupplierCostRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@HiltViewModel
class ProductListViewModel @Inject constructor(
    private val repository: ProductRepository,
    private val supplierCostRepository: SupplierCostRepository
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val brand = MutableStateFlow<String?>(null)
    private val category = MutableStateFlow<String?>(null)

    val productList: StateFlow<List<ProductEntity>> = filtersFlow()
        .flatMapLatest { (q, b, c) ->
            repository.observeProducts(q, b, c)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val queryState: StateFlow<String> = query
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    val brandState: StateFlow<String?> = brand
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val categoryState: StateFlow<String?> = category
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val topMonthly: StateFlow<List<TopSellingItem>> = repository.observeTopSellingByMonth(
        year = LocalDate.now().year.toString(),
        month = "%02d".format(LocalDate.now().monthValue),
        limit = 5
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _remoteMonthlyComparison = MutableStateFlow<List<MonthlySalesPoint>>(emptyList())
    private val localMonthlyComparison: StateFlow<List<MonthlySalesPoint>> = repository
        .observeLocalMonthlyComparison(LocalDate.now().year)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val _usingLocalComparisonFallback = MutableStateFlow(false)
    val usingLocalComparisonFallback: StateFlow<Boolean> = _usingLocalComparisonFallback
    private val _lastRemoteSyncEpochMs = MutableStateFlow<Long?>(null)
    val lastRemoteSyncEpochMs: StateFlow<Long?> = _lastRemoteSyncEpochMs
    val monthlyComparison: StateFlow<List<MonthlySalesPoint>> = combine(
        _remoteMonthlyComparison,
        localMonthlyComparison,
        _usingLocalComparisonFallback
    ) { remote, local, useFallback ->
        if (useFallback || remote.isEmpty()) local else remote
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val lowStockCount: StateFlow<Int> = productList
        .map { products -> products.count { it.stockCurrent <= it.stockMin } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _costDialogProductId = MutableStateFlow<String?>(null)
    val costDialogProductId: StateFlow<String?> = _costDialogProductId
    val supplierOffersForDialog: StateFlow<List<ProductSupplierOfferRow>> = _costDialogProductId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else supplierCostRepository.observePurchaseOffersForProduct(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val availableBrands: StateFlow<List<String>> = productList
        .combine(queryState) { products, _ ->
            products.map { it.brand }.distinct().sorted()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val availableCategories: StateFlow<List<String>> = productList
        .combine(queryState) { products, _ ->
            products.map { it.category }.distinct().sorted()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _barcodeStockUi = MutableStateFlow<BarcodeStockUi>(BarcodeStockUi.Hidden)
    val barcodeStockUi: StateFlow<BarcodeStockUi> = _barcodeStockUi
    private val _barcodeScanError = MutableStateFlow<String?>(null)
    val barcodeScanError: StateFlow<String?> = _barcodeScanError

    companion object {
        const val DEFAULT_CONTINUOUS_SCAN_SECONDS = 60
        private const val MIN_SESSION_SECONDS = 5
        private const val MAX_SESSION_SECONDS = 600
    }

    private val _continuousSessionDurationDraft = MutableStateFlow(DEFAULT_CONTINUOUS_SCAN_SECONDS.toString())
    val continuousSessionDurationDraft: StateFlow<String> = _continuousSessionDurationDraft.asStateFlow()

    private val _continuousSessionEndsAtMs = MutableStateFlow<Long?>(null)
    val continuousSessionEndsAtMs: StateFlow<Long?> = _continuousSessionEndsAtMs

    private val _continuousRemainingSeconds = MutableStateFlow<Int?>(null)
    val continuousRemainingSeconds: StateFlow<Int?> = _continuousRemainingSeconds

    private val _continuousScanLines = MutableStateFlow<List<ContinuousScanLine>>(emptyList())
    val continuousScanLines: StateFlow<List<ContinuousScanLine>> = _continuousScanLines

    private val _continuousBatchMessage = MutableStateFlow<String?>(null)
    val continuousBatchMessage: StateFlow<String?> = _continuousBatchMessage

    private val _operationMessage = MutableStateFlow<String?>(null)
    val operationMessage: StateFlow<String?> = _operationMessage.asStateFlow()

    /**
     * Se incrementa al iniciar o terminar sesión continua para invalidar hilos antiguos
     * del escáner (la API puede seguir llamando callbacks).
     */
    private var barcodeLoopGeneration: Int = 0

    private var continuousCountdownJob: Job? = null

    init {
        seedSample()
        syncNow()
        loadRemoteMonthlyComparison()
        startRemoteMonthlyAutoRefresh()
    }

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onBrandChange(value: String?) {
        brand.value = value?.takeIf { it.isNotBlank() }
    }

    fun onCategoryChange(value: String?) {
        category.value = value?.takeIf { it.isNotBlank() }
    }

    fun openSupplierCostDialog(productId: String) {
        _costDialogProductId.value = productId
    }

    fun closeSupplierCostDialog() {
        _costDialogProductId.value = null
    }

    fun addSupplierPurchasePrice(productId: String, supplierName: String, purchasePrice: Double, currency: String) {
        viewModelScope.launch {
            supplierCostRepository.addOrUpdatePurchasePrice(
                productId = productId,
                supplierName = supplierName,
                purchasePrice = purchasePrice,
                currency = currency
            )
        }
    }

    fun purchaseOffersFor(productId: String): Flow<List<ProductSupplierOfferRow>> =
        supplierCostRepository.observePurchaseOffersForProduct(productId)

    fun onBarcodeScanned(raw: String) {
        viewModelScope.launch {
            val code = raw.trim()
            if (code.isEmpty()) return@launch
            if (isContinuousSessionActive()) {
                appendContinuousScanLine(code)
                return@launch
            }
            _barcodeScanError.value = null
            val product = repository.getProductByBarcodeOrSku(code)
            _barcodeStockUi.value = if (product == null) {
                BarcodeStockUi.NotFound(code)
            } else {
                BarcodeStockUi.Found(product, code)
            }
        }
    }

    fun dismissBarcodeStockDialog() {
        _barcodeStockUi.value = BarcodeStockUi.Hidden
        _barcodeScanError.value = null
    }

    fun clearBarcodeScanError() {
        _barcodeScanError.value = null
    }

    fun confirmBarcodeMovement(quantity: Int, kind: BarcodeMovementKind) {
        viewModelScope.launch {
            val state = _barcodeStockUi.value
            if (state !is BarcodeStockUi.Found || quantity <= 0) return@launch
            runCatching {
                when (kind) {
                    BarcodeMovementKind.ENTRADA_INVENTARIO ->
                        repository.addStockToProduct(state.product.id, quantity)
                    BarcodeMovementKind.VENTA ->
                        repository.recordSaleForProduct(state.product.id, quantity)
                }
            }.onSuccess {
                _barcodeScanError.value = null
                _barcodeStockUi.value = BarcodeStockUi.Hidden
            }.onFailure { error ->
                _barcodeScanError.value = error.message ?: "No se pudo completar la operación"
            }
        }
    }

    fun updateProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.upsertProduct(
                product.copy(updatedAt = Instant.now(), syncState = "PENDING")
            )
        }
    }

    fun softDeleteProduct(productId: String) {
        viewModelScope.launch {
            repository.softDeleteProduct(productId)
            _operationMessage.value = "Producto eliminado."
        }
    }

    fun sellProduct(productId: String, quantity: Int) {
        viewModelScope.launch {
            runCatching {
                repository.recordSaleForProduct(productId, quantity)
            }.onFailure { e ->
                _operationMessage.value = e.message ?: "No se pudo registrar la venta"
            }.onSuccess {
                _operationMessage.value = "Venta registrada."
            }
        }
    }

    /**
     * Indica si el bucle de escaneo iniciado con [loopId] debe lanzar otra lectura.
     */
    fun shouldContinueBarcodeScanLoop(loopId: Int): Boolean {
        return loopId == barcodeLoopGeneration && isContinuousSessionActive()
    }

    fun onContinuousScanDurationDraftChange(text: String) {
        val filtered = text.filter { ch -> ch.isDigit() }.take(3)
        _continuousSessionDurationDraft.value = filtered
    }

    /**
     * Inicia ventana en la que cada lectura de código se va acumulando en lista.
     * El lector físico puede cerrarse entre capturas (API Google); UI encadena nueva lectura hasta agotar el tiempo.
     */
    /** Devuelve un id que la Activity debe usar al encadenar lecturas para evitar carreras. */
    fun startContinuousScanSession(): Int {
        val seconds = parseSessionSeconds(_continuousSessionDurationDraft.value)
        continuousCountdownJob?.cancel()
        _continuousBatchMessage.value = null
        _continuousScanLines.value = emptyList()
        barcodeLoopGeneration++
        val loopId = barcodeLoopGeneration
        val ends = System.currentTimeMillis() + seconds * 1000L
        _continuousSessionEndsAtMs.value = ends
        _continuousRemainingSeconds.value = seconds

        continuousCountdownJob = viewModelScope.launch {
            while (isActive) {
                val end = _continuousSessionEndsAtMs.value ?: break
                val rem = (((end - System.currentTimeMillis()) + 999) / 1000).toInt().coerceAtLeast(0)
                _continuousRemainingSeconds.value = rem
                if (rem <= 0) break
                delay(250)
            }
        }
        return loopId
    }

    fun endContinuousScanSession() {
        barcodeLoopGeneration++
        continuousCountdownJob?.cancel()
        continuousCountdownJob = null
        _continuousSessionEndsAtMs.value = null
        _continuousRemainingSeconds.value = null
        _continuousScanLines.value = emptyList()
        _continuousBatchMessage.value = null
    }

    fun dismissContinuousScanMessage() {
        _continuousBatchMessage.value = null
    }

    fun dismissOperationMessage() {
        _operationMessage.value = null
    }

    fun clearSaleErrorBanner() {
        _barcodeScanError.value = null
    }

    fun updateContinuousLineQuantity(rowId: String, quantity: Int) {
        val q = quantity.coerceAtLeast(1)
        _continuousScanLines.update { list ->
            list.map { line -> if (line.rowId == rowId) line.copy(quantity = q) else line }
        }
    }

    fun removeContinuousScanLine(rowId: String) {
        _continuousScanLines.update { list -> list.filter { it.rowId != rowId } }
    }

    fun applyContinuousSessionAsSales() {
        viewModelScope.launch {
            applyBatch(isSale = true)
        }
    }

    fun applyContinuousSessionAsStockIn() {
        viewModelScope.launch {
            applyBatch(isSale = false)
        }
    }

    private suspend fun appendContinuousScanLine(code: String) {
        val product = repository.getProductByBarcodeOrSku(code)
        _continuousScanLines.update { current ->
            if (product != null) {
                val idx = current.indexOfFirst { it.product?.id == product.id }
                if (idx >= 0) {
                    current.toMutableList().apply {
                        val old = this[idx]
                        this[idx] = old.copy(quantity = old.quantity + 1)
                    }
                } else {
                    current + ContinuousScanLine(scannedCode = code, product = product, quantity = 1)
                }
            } else {
                val idxUnknown = current.indexOfFirst { it.product == null && it.scannedCode == code }
                if (idxUnknown >= 0) {
                    current.toMutableList().apply {
                        val old = this[idxUnknown]
                        this[idxUnknown] = old.copy(quantity = old.quantity + 1)
                    }
                } else {
                    current + ContinuousScanLine(scannedCode = code, product = null, quantity = 1)
                }
            }
        }
    }

    private fun isContinuousSessionActive(): Boolean {
        val ends = _continuousSessionEndsAtMs.value ?: return false
        return System.currentTimeMillis() < ends
    }

    private fun parseSessionSeconds(text: String): Int {
        val n = text.toIntOrNull()
            ?.coerceIn(MIN_SESSION_SECONDS, MAX_SESSION_SECONDS)
            ?: DEFAULT_CONTINUOUS_SCAN_SECONDS
        return n
    }

    private suspend fun applyBatch(isSale: Boolean) {
        val lines = _continuousScanLines.value
        if (lines.isEmpty()) {
            _continuousBatchMessage.value = "No hay líneas en la lista."
            return
        }
        val invalid = lines.filter { it.product == null }
        if (invalid.isNotEmpty()) {
            val codes = invalid.joinToString { it.scannedCode }
            _continuousBatchMessage.value = "Corrige la lista: códigos sin producto ($codes)."
            return
        }
        val errs = mutableListOf<String>()
        for (line in lines) {
            val pid = line.product!!.id
            runCatching {
                if (isSale) {
                    repository.recordSaleForProduct(pid, line.quantity)
                } else {
                    repository.addStockToProduct(pid, line.quantity)
                }
            }.onFailure { e -> errs.add("${line.product.name}: ${e.message}") }
        }
        _continuousBatchMessage.value =
            if (errs.isEmpty()) {
                val action = if (isSale) "Ventas aplicadas." else "Entradas a inventario aplicadas."
                action
            } else {
                "Algunos no se aplicaron:\n${errs.joinToString("\n")}"
            }
        if (errs.isEmpty()) {
            endContinuousScanSession()
        }
    }

    /**
     * Crea o actualiza producto; [newPhotoAbsolutePath] sustituye foto local si no es null.
     * Si [purchasePrice] no es null, registra o actualiza precio de compra por proveedor.
     */
    fun saveProduct(
        existing: ProductEntity?,
        name: String,
        brand: String,
        category: String,
        sku: String,
        barcode: String?,
        stockCurrent: Int,
        stockMin: Int,
        salePrice: Double,
        newPhotoAbsolutePath: String?,
        purchasePrice: Double?,
        purchaseSupplier: String?,
        purchaseCurrency: String
    ) {
        viewModelScope.launch {
            val id = existing?.id ?: UUID.randomUUID().toString()
            val imageUrl = when {
                !newPhotoAbsolutePath.isNullOrBlank() -> newPhotoAbsolutePath.trim()
                else -> existing?.imageUrl
            }
            val now = Instant.now()
            val entity = ProductEntity(
                id = id,
                name = name.trim(),
                brand = brand.trim(),
                category = category.trim(),
                sku = sku.trim(),
                barcode = barcode?.trim()?.takeIf { it.isNotBlank() },
                imageUrl = imageUrl,
                registeredAt = existing?.registeredAt ?: now,
                qtySold = existing?.qtySold ?: 0,
                stockCurrent = stockCurrent,
                stockMin = stockMin,
                salePrice = salePrice,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
                deletedAt = existing?.deletedAt,
                syncState = "PENDING"
            )
            repository.upsertProduct(entity)
            val pp = purchasePrice
            if (pp != null && pp >= 0) {
                val supplier =
                    purchaseSupplier?.trim()?.takeIf { it.isNotEmpty() } ?: "Por defecto"
                val cur = purchaseCurrency.trim().ifBlank { CurrencyDefaults.CODE }
                supplierCostRepository.addOrUpdatePurchasePrice(id, supplier, pp, cur)
            }
        }
    }

    private fun filtersFlow(): Flow<Triple<String, String?, String?>> {
        return combine(query, brand, category) { q, b, c -> Triple(q, b, c) }
    }

    private fun seedSample() {
        viewModelScope.launch {
            if (productList.value.isNotEmpty()) return@launch
            repository.upsertProduct(
                ProductEntity(
                    name = "Pan integral",
                    brand = "Base Bread",
                    category = "Panadería",
                    sku = "PAN-001",
                    barcode = "7501234567890",
                    stockCurrent = 8,
                    stockMin = 10,
                    salePrice = 2.50
                )
            )
        }
    }

    private fun syncNow() {
        viewModelScope.launch {
            repository.syncWithRemote()
        }
    }

    private fun loadRemoteMonthlyComparison() {
        viewModelScope.launch {
            runCatching {
                repository.fetchRemoteMonthlyComparison(LocalDate.now().year)
            }.onSuccess { points ->
                _usingLocalComparisonFallback.value = false
                _remoteMonthlyComparison.update { points }
                _lastRemoteSyncEpochMs.value = Instant.now().toEpochMilli()
            }.onFailure {
                _usingLocalComparisonFallback.value = true
            }
        }
    }

    private fun startRemoteMonthlyAutoRefresh() {
        viewModelScope.launch {
            var retryDelayMs = 15_000L
            while (isActive) {
                val success = runCatching {
                    repository.fetchRemoteMonthlyComparison(LocalDate.now().year)
                }.onSuccess { points ->
                    _usingLocalComparisonFallback.value = false
                    _remoteMonthlyComparison.update { points }
                    _lastRemoteSyncEpochMs.value = Instant.now().toEpochMilli()
                }.onFailure {
                    _usingLocalComparisonFallback.value = true
                }.isSuccess

                if (success) {
                    retryDelayMs = 15_000L
                    delay(5 * 60 * 1000L)
                } else {
                    delay(retryDelayMs)
                    retryDelayMs = min(retryDelayMs * 2, 5 * 60 * 1000L)
                }
            }
        }
    }
}
