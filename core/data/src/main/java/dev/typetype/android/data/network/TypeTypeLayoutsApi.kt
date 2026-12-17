package dev.typetype.android.data.network

import dev.typetype.android.data.network.dto.LayoutDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

interface TypeTypeLayoutsApi {
    @GET("settings/layouts/{name}")
    suspend fun layout(@Path("name") name: String): Response<LayoutDto>

    @PUT("settings/layouts/{name}")
    suspend fun saveLayout(@Path("name") name: String, @Body body: LayoutDto): Response<LayoutDto>
}
