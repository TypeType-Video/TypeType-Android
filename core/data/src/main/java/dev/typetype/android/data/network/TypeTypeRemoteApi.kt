package dev.typetype.android.data.network

import dev.typetype.android.data.network.dto.RemoteCommandBody
import dev.typetype.android.data.network.dto.RemoteTvDto
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Streaming

interface TypeTypeRemoteApi {
    @GET("remote/devices")
    suspend fun tvs(): Response<List<RemoteTvDto>>

    @POST("remote/devices/{deviceId}/commands")
    suspend fun send(@Path("deviceId") deviceId: String, @Body body: RemoteCommandBody): Response<Unit>

    @Streaming
    @GET("remote/devices/{deviceId}/events")
    suspend fun events(
        @Path("deviceId") deviceId: String,
        @Header("Accept") accept: String = "text/event-stream",
    ): Response<ResponseBody>
}
