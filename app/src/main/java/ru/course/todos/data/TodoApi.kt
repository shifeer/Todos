package ru.course.todos.data

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName
import retrofit2.http.*
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

data class StorageObject(
    val id: String,
    val payload: JsonElement,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("changed_at") val changedAt: Long,
    @SerializedName("last_updated_by") val lastUpdatedBy: String
)

data class ObjectsResponse(val objects: List<StorageObject>, val revision: Long)
data class ObjectResponse(@SerializedName("object") val item: StorageObject?, val revision: Long)
interface TodoApi {
    @GET("objects")
    suspend fun getAll(): ObjectsResponse
    @POST("objects")
    suspend fun create(
        @Header("X-Last-Known-Revision") revision: Long,
        @Body item: StorageObject
    ): ObjectResponse

    @PUT("objects/{id}")
    suspend fun update(
        @Path("id") id: String,
        @Header("X-Last-Known-Revision") revision: Long,
        @Body item: StorageObject
    ): ObjectResponse

    @DELETE("objects/{id}")
    suspend fun delete(
        @Path("id") id: String,
        @Header("X-Last-Known-Revision") revision: Long
    ): ObjectResponse
}

fun createApi(token: () -> String): TodoApi =
    Retrofit.Builder().baseUrl("https://hive.mrdekk.ru/todo/").client(
        OkHttpClient.Builder().callTimeout(20, TimeUnit.SECONDS).addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder().header("Authorization", "Bearer ${token()}").build()
            )
        }.build()
    ).addConverterFactory(GsonConverterFactory.create()).build().create(TodoApi::class.java)
