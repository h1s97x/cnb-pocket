package dev.h1s97x.cnbpocket.core.net

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dev.h1s97x.cnbpocket.api.generated.apis.WorkspaceApi
import dev.h1s97x.cnbpocket.core.json.CnbJson
import okhttp3.MediaType.Companion.toMediaType
import org.junit.Assert.assertNotNull
import org.junit.Test
import retrofit2.Retrofit

class GeneratedApiTest {
    @Test
    fun generatedServiceIntegratesWithProjectJsonConverter() {
        val api = Retrofit.Builder()
            .baseUrl("https://api.cnb.cool/")
            .addConverterFactory(CnbJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(WorkspaceApi::class.java)
        assertNotNull(api)
    }
}
