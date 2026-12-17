package com.example.restoranapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.restoranapp.model.CreateOrderRequest
import com.example.restoranapp.model.MenuItem
import com.example.restoranapp.model.OrderDetail
import com.example.restoranapp.model.OrderItemRequest
import com.example.restoranapp.model.UpdateStatusRequest
import com.example.restoranapp.network.ApiErrorMapper
import com.example.restoranapp.network.RestoranApiService
import com.example.restoranapp.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class CartItem(
    val menu: MenuItem,
    val jumlahPorsi: Int
) {
    val subtotalRupiah: Long
        get() = menu.hargaRupiah * jumlahPorsi
}

data class RestoranUiState(
    // Menu
    val isLoadingMenu: Boolean = false,
    val menuList: List<MenuItem> = emptyList(),
    val menuError: String? = null,

    // Keranjang & Buat Pesanan
    val nomorMejaInput: String = "",
    val cart: Map<String, CartItem> = emptyMap(),
    val pendingIdempotencyKey: String? = null,
    val isSubmittingOrder: Boolean = false,
    val orderSuccessMessage: String? = null,
    val orderError: String? = null,

    // Daftar & Riwayat Pesanan
    val isLoadingOrders: Boolean = false,
    val isLoadingMoreOrders: Boolean = false,
    val orders: List<OrderDetail> = emptyList(),
    val sebelumBerikutnya: Int? = null,
    val tanggalAwal: String? = null,
    val tanggalAkhir: String? = null,
    val ordersError: String? = null,

    // Detail & Update Status Pesanan
    val isLoadingOrderDetail: Boolean = false,
    val isUpdatingStatus: Boolean = false,
    val selectedOrder: OrderDetail? = null,
    val detailError: String? = null,
    val statusUpdateMessage: String? = null
) {
    val totalKeranjangRupiah: Long
        get() = cart.values.sumOf { it.subtotalRupiah }

    val totalItemKeranjang: Int
        get() = cart.values.sumOf { it.jumlahPorsi }
}

class RestoranViewModel(
    private val apiService: RestoranApiService = RetrofitClient.apiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(RestoranUiState())
    val uiState: StateFlow<RestoranUiState> = _uiState.asStateFlow()

    init {
        loadMenu()
        refreshOrders()
    }

    // --- MENU ---
    fun loadMenu() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMenu = true, menuError = null) }
            try {
                val response = apiService.getMenu()
                if (response.isSuccessful) {
                    val items = response.body()?.data.orEmpty()
                    _uiState.update {
                        it.copy(
                            isLoadingMenu = false,
                            menuList = items,
                            menuError = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingMenu = false,
                            menuError = ApiErrorMapper.extractErrorMessage(
                                response,
                                "Gagal memuat daftar menu"
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingMenu = false,
                        menuError = ApiErrorMapper.mapThrowable(e, "Gagal memuat daftar menu")
                    )
                }
            }
        }
    }

    // --- KERANJANG & BUAT PESANAN ---
    fun onNomorMejaChange(value: String) {
        val filtered = value.filter { it.isDigit() }
        _uiState.update {
            it.copy(
                nomorMejaInput = filtered,
                orderError = null,
                pendingIdempotencyKey = null
            )
        }
    }

    fun addToCart(menu: MenuItem) {
        _uiState.update { state ->
            val current = state.cart[menu.kodeMakanan]
            val nextQty = (current?.jumlahPorsi ?: 0) + 1
            val updatedCart = state.cart.toMutableMap().apply {
                put(menu.kodeMakanan, CartItem(menu = menu, jumlahPorsi = nextQty))
            }
            state.copy(
                cart = updatedCart,
                orderError = null,
                orderSuccessMessage = null,
                pendingIdempotencyKey = null
            )
        }
    }

    fun updateCartQuantity(kodeMakanan: String, delta: Int) {
        _uiState.update { state ->
            val current = state.cart[kodeMakanan] ?: return@update state
            val nextQty = current.jumlahPorsi + delta
            val updatedCart = state.cart.toMutableMap()
            if (nextQty <= 0) {
                updatedCart.remove(kodeMakanan)
            } else {
                updatedCart[kodeMakanan] = current.copy(jumlahPorsi = nextQty)
            }
            state.copy(
                cart = updatedCart,
                orderError = null,
                orderSuccessMessage = null,
                pendingIdempotencyKey = null
            )
        }
    }

    fun clearCart() {
        _uiState.update {
            it.copy(
                cart = emptyMap(),
                nomorMejaInput = "",
                pendingIdempotencyKey = null
            )
        }
    }

    fun submitOrder() {
        val currentState = _uiState.value
        val nomorMeja = currentState.nomorMejaInput.toIntOrNull()
        if (nomorMeja == null || nomorMeja <= 0) {
            _uiState.update { it.copy(orderError = "Masukkan nomor meja yang valid") }
            return
        }
        if (currentState.cart.isEmpty()) {
            _uiState.update { it.copy(orderError = "Keranjang pesanan masih kosong") }
            return
        }

        val idempotencyKey = currentState.pendingIdempotencyKey ?: UUID.randomUUID().toString()
        val request = CreateOrderRequest(
            nomorMeja = nomorMeja,
            items = currentState.cart.values.map { cartItem ->
                OrderItemRequest(
                    kodeMakanan = cartItem.menu.kodeMakanan,
                    jumlahPorsi = cartItem.jumlahPorsi
                )
            }
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmittingOrder = true,
                    orderError = null,
                    orderSuccessMessage = null,
                    pendingIdempotencyKey = idempotencyKey
                )
            }
            try {
                val response = apiService.createOrder(
                    idempotencyKey = idempotencyKey,
                    request = request
                )
                if (response.isSuccessful) {
                    val createdOrder = response.body()?.data
                    _uiState.update { state ->
                        val updatedOrders = if (createdOrder != null) {
                            listOf(createdOrder) + state.orders.filterNot { it.id == createdOrder.id }
                        } else {
                            state.orders
                        }
                        state.copy(
                            isSubmittingOrder = false,
                            cart = emptyMap(),
                            nomorMejaInput = "",
                            pendingIdempotencyKey = null,
                            selectedOrder = createdOrder ?: state.selectedOrder,
                            orders = updatedOrders,
                            orderSuccessMessage = if (createdOrder != null) {
                                "Pesanan #${createdOrder.id} untuk meja ${createdOrder.nomorMeja} berhasil dibuat"
                            } else {
                                "Pesanan berhasil dibuat"
                            }
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isSubmittingOrder = false,
                            orderError = ApiErrorMapper.extractErrorMessage(
                                response,
                                "Gagal membuat pesanan"
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmittingOrder = false,
                        orderError = ApiErrorMapper.mapThrowable(e, "Gagal membuat pesanan")
                    )
                }
            }
        }
    }

    // --- DAFTAR PESANAN & PAGINASI ---
    fun setDateFilter(tanggalAwal: String?, tanggalAkhir: String?) {
        _uiState.update {
            it.copy(
                tanggalAwal = tanggalAwal?.takeIf { s -> s.isNotBlank() },
                tanggalAkhir = tanggalAkhir?.takeIf { s -> s.isNotBlank() }
            )
        }
        refreshOrders()
    }

    fun refreshOrders() {
        val filterAwal = _uiState.value.tanggalAwal
        val filterAkhir = _uiState.value.tanggalAkhir

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingOrders = true,
                    ordersError = null,
                    sebelumBerikutnya = null
                )
            }
            try {
                val response = apiService.getOrders(
                    sebelum = null,
                    tanggalAwal = filterAwal,
                    tanggalAkhir = filterAkhir
                )
                if (response.isSuccessful) {
                    val body = response.body()
                    _uiState.update {
                        it.copy(
                            isLoadingOrders = false,
                            orders = body?.data.orEmpty(),
                            sebelumBerikutnya = body?.sebelumBerikutnya,
                            ordersError = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingOrders = false,
                            ordersError = ApiErrorMapper.extractErrorMessage(
                                response,
                                "Gagal memuat daftar pesanan"
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingOrders = false,
                        ordersError = ApiErrorMapper.mapThrowable(e, "Gagal memuat daftar pesanan")
                    )
                }
            }
        }
    }

    fun loadMoreOrders() {
        val state = _uiState.value
        val cursor = state.sebelumBerikutnya ?: return
        if (state.isLoadingMoreOrders || state.isLoadingOrders) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreOrders = true, ordersError = null) }
            try {
                val response = apiService.getOrders(
                    sebelum = cursor,
                    tanggalAwal = state.tanggalAwal,
                    tanggalAkhir = state.tanggalAkhir
                )
                if (response.isSuccessful) {
                    val body = response.body()
                    val nextItems = body?.data.orEmpty()
                    _uiState.update { current ->
                        val existingIds = current.orders.map { it.id }.toSet()
                        val merged = current.orders + nextItems.filterNot { it.id in existingIds }
                        current.copy(
                            isLoadingMoreOrders = false,
                            orders = merged,
                            sebelumBerikutnya = body?.sebelumBerikutnya
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingMoreOrders = false,
                            ordersError = ApiErrorMapper.extractErrorMessage(
                                response,
                                "Gagal memuat pesanan berikutnya"
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingMoreOrders = false,
                        ordersError = ApiErrorMapper.mapThrowable(e, "Gagal memuat pesanan berikutnya")
                    )
                }
            }
        }
    }

    // --- DETAIL & UPDATE STATUS ---
    fun loadOrderDetail(orderId: Int) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingOrderDetail = true,
                    detailError = null,
                    statusUpdateMessage = null
                )
            }
            try {
                val response = apiService.getOrderDetail(id = orderId)
                if (response.isSuccessful) {
                    val detail = response.body()?.data
                    _uiState.update {
                        it.copy(
                            isLoadingOrderDetail = false,
                            selectedOrder = detail,
                            detailError = if (detail == null) "Data detail pesanan kosong" else null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingOrderDetail = false,
                            detailError = ApiErrorMapper.extractErrorMessage(
                                response,
                                "Gagal memuat detail pesanan"
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingOrderDetail = false,
                        detailError = ApiErrorMapper.mapThrowable(e, "Gagal memuat detail pesanan")
                    )
                }
            }
        }
    }

    fun updateOrderStatus(orderId: Int, newStatus: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isUpdatingStatus = true,
                    detailError = null,
                    statusUpdateMessage = null
                )
            }
            try {
                val response = apiService.updateOrderStatus(
                    id = orderId,
                    request = UpdateStatusRequest(status = newStatus)
                )
                if (response.isSuccessful) {
                    val updated = response.body()?.data
                    _uiState.update { state ->
                        val nextSelected = updated ?: state.selectedOrder?.copy(status = newStatus)
                        val nextOrders = state.orders.map { item ->
                            if (item.id == orderId) {
                                updated ?: item.copy(status = newStatus)
                            } else {
                                item
                            }
                        }
                        state.copy(
                            isUpdatingStatus = false,
                            selectedOrder = nextSelected,
                            orders = nextOrders,
                            statusUpdateMessage = "Status pesanan #$orderId diubah menjadi '$newStatus'"
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isUpdatingStatus = false,
                            detailError = ApiErrorMapper.extractErrorMessage(
                                response,
                                "Gagal memperbarui status pesanan"
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isUpdatingStatus = false,
                        detailError = ApiErrorMapper.mapThrowable(e, "Gagal memperbarui status pesanan")
                    )
                }
            }
        }
    }

    fun clearSelectedOrder() {
        _uiState.update { it.copy(selectedOrder = null, detailError = null, statusUpdateMessage = null) }
    }

    fun consumeMessages() {
        _uiState.update {
            it.copy(
                orderSuccessMessage = null,
                orderError = null,
                statusUpdateMessage = null
            )
        }
    }
}
