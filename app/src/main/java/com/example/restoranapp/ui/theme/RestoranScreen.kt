package com.example.restoranapp.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.restoranapp.model.MenuItem
import com.example.restoranapp.model.OrderDetail
import com.example.restoranapp.viewmodel.RestoranUiState
import com.example.restoranapp.viewmodel.RestoranViewModel

private val ORDER_STATUS_OPTIONS = listOf("baru", "diproses", "selesai", "dibatalkan")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestoranScreen(
    uiState: RestoranUiState,
    viewModel: RestoranViewModel,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(
        uiState.orderSuccessMessage,
        uiState.orderError,
        uiState.statusUpdateMessage
    ) {
        val message = uiState.orderSuccessMessage
            ?: uiState.orderError
            ?: uiState.statusUpdateMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeMessages()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    val titleText = when (selectedTab) {
                        0 -> "Menu & Pesanan"
                        1 -> "Daftar Pesanan"
                        else -> "Detail Pesanan"
                    }
                    Text(text = titleText, fontWeight = FontWeight.SemiBold)
                },
                actions = {
                    when (selectedTab) {
                        0 -> IconButton(onClick = { viewModel.loadMenu() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Muat Ulang Menu")
                        }
                        1 -> IconButton(onClick = { viewModel.refreshOrders() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Muat Ulang Pesanan")
                        }
                        2 -> uiState.selectedOrder?.let { order ->
                            IconButton(onClick = { viewModel.loadOrderDetail(order.id) }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Muat Ulang Detail")
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.RestaurantMenu, contentDescription = null) },
                    label = {
                        val badge = if (uiState.totalItemKeranjang > 0) {
                            "Menu (${uiState.totalItemKeranjang})"
                        } else {
                            "Menu"
                        }
                        Text(badge)
                    }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                        if (uiState.orders.isEmpty() && !uiState.isLoadingOrders) {
                            viewModel.refreshOrders()
                        }
                    },
                    icon = { Icon(Icons.Default.ReceiptLong, contentDescription = null) },
                    label = { Text("Pesanan") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.ShoppingCart, contentDescription = null) },
                    label = { Text("Detail") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> MenuAndCartTab(
                    uiState = uiState,
                    onAddToCart = viewModel::addToCart,
                    onUpdateQuantity = viewModel::updateCartQuantity,
                    onNomorMejaChange = viewModel::onNomorMejaChange,
                    onClearCart = viewModel::clearCart,
                    onSubmitOrder = {
                        viewModel.submitOrder()
                    }
                )
                1 -> OrdersTab(
                    uiState = uiState,
                    onApplyDateFilter = viewModel::setDateFilter,
                    onLoadMore = viewModel::loadMoreOrders,
                    onSelectOrder = { orderId ->
                        viewModel.loadOrderDetail(orderId)
                        selectedTab = 2
                    }
                )
                else -> OrderDetailTab(
                    uiState = uiState,
                    onUpdateStatus = { orderId, status ->
                        viewModel.updateOrderStatus(orderId, status)
                    },
                    onBackToOrders = { selectedTab = 1 }
                )
            }
        }
    }
}

@Composable
private fun MenuAndCartTab(
    uiState: RestoranUiState,
    onAddToCart: (MenuItem) -> Unit,
    onUpdateQuantity: (String, Int) -> Unit,
    onNomorMejaChange: (String) -> Unit,
    onClearCart: () -> Unit,
    onSubmitOrder: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Daftar Menu",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (uiState.isLoadingMenu) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (uiState.menuError != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = uiState.menuError,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        } else if (uiState.menuList.isEmpty()) {
            item {
                Text("Belum ada menu tersedia.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(uiState.menuList, key = { it.kodeMakanan }) { menu ->
                val qtyInCart = uiState.cart[menu.kodeMakanan]?.jumlahPorsi ?: 0
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = menu.namaMakanan,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Kode: ${menu.kodeMakanan}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatRupiah(menu.hargaRupiah),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (qtyInCart == 0) {
                            Button(onClick = { onAddToCart(menu) }) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tambah")
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onUpdateQuantity(menu.kodeMakanan, -1) }) {
                                    Icon(Icons.Default.Remove, contentDescription = "Kurangi porsi")
                                }
                                Text(
                                    text = qtyInCart.toString(),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                IconButton(onClick = { onUpdateQuantity(menu.kodeMakanan, 1) }) {
                                    Icon(Icons.Default.Add, contentDescription = "Tambah porsi")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Keranjang Pesanan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.nomorMejaInput,
                        onValueChange = onNomorMejaChange,
                        label = { Text("Nomor Meja") },
                        placeholder = { Text("Contoh: 5") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (uiState.cart.isEmpty()) {
                        Text(
                            text = "Keranjang masih kosong. Pilih menu di atas untuk memesan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        uiState.cart.values.forEach { cartItem ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${cartItem.menu.namaMakanan} x${cartItem.jumlahPorsi}",
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = formatRupiah(cartItem.subtotalRupiah),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onUpdateQuantity(cartItem.menu.kodeMakanan, -1) }) {
                                        Icon(Icons.Default.Remove, contentDescription = "Kurangi")
                                    }
                                    IconButton(onClick = { onUpdateQuantity(cartItem.menu.kodeMakanan, 1) }) {
                                        Icon(Icons.Default.Add, contentDescription = "Tambah")
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total (${uiState.totalItemKeranjang} porsi)", fontWeight = FontWeight.SemiBold)
                            Text(
                                text = formatRupiah(uiState.totalKeranjangRupiah),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onClearCart,
                            enabled = !uiState.isSubmittingOrder && (uiState.cart.isNotEmpty() || uiState.nomorMejaInput.isNotEmpty()),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Reset")
                        }
                        Button(
                            onClick = onSubmitOrder,
                            enabled = !uiState.isSubmittingOrder && uiState.cart.isNotEmpty(),
                            modifier = Modifier.weight(2f)
                        ) {
                            if (uiState.isSubmittingOrder) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Mengirim...")
                            } else {
                                Text("Kirim Pesanan")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrdersTab(
    uiState: RestoranUiState,
    onApplyDateFilter: (String?, String?) -> Unit,
    onLoadMore: () -> Unit,
    onSelectOrder: (Int) -> Unit
) {
    var startDateInput by remember(uiState.tanggalAwal) { mutableStateOf(uiState.tanggalAwal.orEmpty()) }
    var endDateInput by remember(uiState.tanggalAkhir) { mutableStateOf(uiState.tanggalAkhir.orEmpty()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Filter Tanggal (YYYY-MM-DD)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = startDateInput,
                            onValueChange = { startDateInput = it },
                            label = { Text("Tanggal Awal") },
                            placeholder = { Text("2026-12-01") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endDateInput,
                            onValueChange = { endDateInput = it },
                            label = { Text("Tanggal Akhir") },
                            placeholder = { Text("2026-12-17") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                startDateInput = ""
                                endDateInput = ""
                                onApplyDateFilter(null, null)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Hapus Filter")
                        }
                        Button(
                            onClick = {
                                onApplyDateFilter(
                                    startDateInput.trim().ifBlank { null },
                                    endDateInput.trim().ifBlank { null }
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Terapkan")
                        }
                    }
                }
            }
        }

        if (uiState.isLoadingOrders) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (uiState.ordersError != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = uiState.ordersError,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        } else if (uiState.orders.isEmpty()) {
            item {
                Text(
                    text = "Tidak ada data pesanan.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        } else {
            items(uiState.orders, key = { it.id }) { order ->
                OrderSummaryCard(
                    order = order,
                    onClick = { onSelectOrder(order.id) }
                )
            }

            if (uiState.sebelumBerikutnya != null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (uiState.isLoadingMoreOrders) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        } else {
                            OutlinedButton(onClick = onLoadMore) {
                                Text("Muat Lebih Banyak (sebelum #${uiState.sebelumBerikutnya})")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderSummaryCard(
    order: OrderDetail,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pesanan #${order.id} • Meja ${order.nomorMeja}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = orderStatusColor(order.status).copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = order.status.uppercase(),
                        color = orderStatusColor(order.status),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = order.dibuatPada ?: "Waktu tidak tersedia",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatRupiah(order.totalRupiah),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun OrderDetailTab(
    uiState: RestoranUiState,
    onUpdateStatus: (Int, String) -> Unit,
    onBackToOrders: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (uiState.isLoadingOrderDetail) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (uiState.detailError != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = uiState.detailError,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        val order = uiState.selectedOrder
        if (order == null && !uiState.isLoadingOrderDetail) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pilih salah satu pesanan dari tab Pesanan untuk melihat detail dan memperbarui status.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = onBackToOrders) {
                        Text("Ke Daftar Pesanan")
                    }
                }
            }
        } else if (order != null) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Pesanan #${order.id}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Nomor Meja: ${order.nomorMeja}")
                        Text(
                            text = "Status Saat Ini: ${order.status.uppercase()}",
                            color = orderStatusColor(order.status),
                            fontWeight = FontWeight.Bold
                        )
                        order.dibuatPada?.let {
                            Text(
                                text = "Dibuat pada: $it",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            text = "Total: ${formatRupiah(order.totalRupiah)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Ubah Status Pesanan",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ORDER_STATUS_OPTIONS.take(2).forEach { statusOption ->
                                FilterChip(
                                    selected = order.status.equals(statusOption, ignoreCase = true),
                                    onClick = { onUpdateStatus(order.id, statusOption) },
                                    enabled = !uiState.isUpdatingStatus,
                                    label = { Text(statusOption) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ORDER_STATUS_OPTIONS.drop(2).forEach { statusOption ->
                                FilterChip(
                                    selected = order.status.equals(statusOption, ignoreCase = true),
                                    onClick = { onUpdateStatus(order.id, statusOption) },
                                    enabled = !uiState.isUpdatingStatus,
                                    label = { Text(statusOption) }
                                )
                            }
                        }
                        if (uiState.isUpdatingStatus) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Memperbarui status...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Item Pesanan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            val detailItems = order.items.orEmpty()
            if (detailItems.isEmpty()) {
                item {
                    Text(
                        text = "Rincian item tidak tersedia pada respons ini.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(detailItems) { item ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.namaMakanan ?: item.kodeMakanan,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Kode: ${item.kodeMakanan} • ${item.jumlahPorsi} porsi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val subtotal = item.subtotalRupiah
                                ?: ((item.hargaRupiah ?: 0L) * item.jumlahPorsi)
                            Text(
                                text = formatRupiah(subtotal),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}