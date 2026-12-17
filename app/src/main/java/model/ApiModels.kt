package com.example.restoranapp.model

import com.google.gson.annotations.SerializedName

// --- MENU ---
data class MenuResponse(
    val data: List<MenuItem> = emptyList()
)

data class MenuItem(
    @SerializedName("kode_makanan") val kodeMakanan: String,
    @SerializedName("nama_makanan") val namaMakanan: String,
    @SerializedName("harga_rupiah") val hargaRupiah: Long
)

// --- BUAT PESANAN (POST) ---
data class CreateOrderRequest(
    @SerializedName("nomor_meja") val nomorMeja: Int,
    val items: List<OrderItemRequest>
)

data class OrderItemRequest(
    @SerializedName("kode_makanan") val kodeMakanan: String,
    @SerializedName("jumlah_porsi") val jumlahPorsi: Int
)

// --- UPDATE STATUS (PATCH) ---
data class UpdateStatusRequest(
    val status: String
)

// --- RESPONS DETAIL & DAFTAR PESANAN ---
data class SingleOrderResponse(
    val data: OrderDetail
)

data class OrderListResponse(
    val data: List<OrderDetail> = emptyList(),
    @SerializedName("sebelum_berikutnya") val sebelumBerikutnya: Int? = null
)

data class OrderDetail(
    val id: Int,
    @SerializedName("nomor_meja") val nomorMeja: Int,
    val status: String, // "baru", "diproses", "selesai", "dibatalkan"
    @SerializedName("total_rupiah") val totalRupiah: Long,
    @SerializedName("dibuat_pada") val dibuatPada: String? = null,
    val items: List<OrderItemDetail>? = null
)

data class OrderItemDetail(
    @SerializedName("kode_makanan") val kodeMakanan: String,
    @SerializedName("nama_makanan") val namaMakanan: String? = null,
    @SerializedName("harga_rupiah") val hargaRupiah: Long? = null,
    @SerializedName("jumlah_porsi") val jumlahPorsi: Int,
    @SerializedName("subtotal_rupiah") val subtotalRupiah: Long? = null
)

// --- ERROR RESPONSE ---
data class ApiErrorResponse(
    val pesan: String? = null,
    val message: String? = null,
    val error: String? = null
)