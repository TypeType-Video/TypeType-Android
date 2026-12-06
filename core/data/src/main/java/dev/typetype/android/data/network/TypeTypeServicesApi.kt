package dev.typetype.android.data.network

import dev.typetype.android.data.network.dto.ServiceDto
import retrofit2.Response
import retrofit2.http.GET

interface TypeTypeServicesApi {
    @GET("services")
    suspend fun services(): Response<List<ServiceDto>>
}
