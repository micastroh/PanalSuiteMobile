package cl.panalbit.panalsuite.data.remote

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.time.LocalDateTime
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer

class MockInterceptor(private val context: Context) : Interceptor {

    private val gson = Gson()

    private inline fun <reified T> readAsset(fileName: String): T =
        context.assets.open("mock/$fileName").bufferedReader().use {
            gson.fromJson(it, object : TypeToken<T>() {}.type)
        }

    private fun bodyOf(request: Request): String {
        val buffer = Buffer()
        request.body?.writeTo(buffer)
        return buffer.readUtf8()
    }

    private fun respond(request: Request, code: Int, data: Any): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("MOCK")
            .body(gson.toJson(data).toResponseBody("application/json".toMediaType()))
            .build()

    private fun now() = LocalDateTime.now().toString().take(16)

    @Synchronized
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        return respond(request, 404, mapOf("error" to "Route not found"))
    }
}