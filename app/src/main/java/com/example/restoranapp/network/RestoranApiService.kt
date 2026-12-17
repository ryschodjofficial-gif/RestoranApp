package com.example.restoranapp.network

import com.example.restoranapp.model.*
import retrofit2.Response
import retrofit2.http.*

interface RestoranApiService {

    @GET("menu.php")
    suspend fun getMenu(): Response<MenuResponse>

    @POST("pesanan.php")
    suspend fun createOrder(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CreateOrderRequest
    ): Response<SingleOrderResponse>

    @GET("pesanan.php")
    suspend fun getOrders(
        @Query("sebelum") sebelum: Int? = null,
        @Query("tanggal_awal") tanggalAwal: String? = null,
        @Query("tanggal_akhir") tanggalAkhir: String? = null
    ): Response<OrderListResponse>

    @GET("pesanan.php")
    suspend fun getOrderDetail(
        @Query("id") id: Int
    ): Response<SingleOrderResponse>

    @PATCH("pesanan.php")
    suspend fun updateOrderStatus(
        @Query("id") id: Int,
        @Body request: UpdateStatusRequest
    ): Response<SingleOrderResponse>
}