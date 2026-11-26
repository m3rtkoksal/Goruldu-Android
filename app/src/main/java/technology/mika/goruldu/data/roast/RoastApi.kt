package technology.mika.goruldu.data.roast

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url

interface RoastApi {

    @POST
    suspend fun roasts(
        @Url url: String,
        @Header(APP_KEY_HEADER) appKey: String?,
        @Body request: RoastRequest,
    ): Response<RoastResponse>

    companion object {
        const val APP_KEY_HEADER = "x-app-key"
        const val ROASTS_PATH = "/v1/roasts"
    }
}
