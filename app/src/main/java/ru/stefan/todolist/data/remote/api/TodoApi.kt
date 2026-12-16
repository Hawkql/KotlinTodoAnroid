package ru.stefan.todolist.data.remote.api

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface TodoApi {

    @GET("objects")
    suspend fun getAll(): ObjectsResponse

    @POST("objects")
    suspend fun create(
        @Header(REVISION_HEADER) revision: Long,
        @Body item: StorageObject,
    ): ObjectResponse

    @PUT("objects/{id}")
    suspend fun update(
        @Path("id") id: String,
        @Header(REVISION_HEADER) revision: Long,
        @Body item: StorageObject,
    ): ObjectResponse

    @DELETE("objects/{id}")
    suspend fun delete(
        @Path("id") id: String,
        @Header(REVISION_HEADER) revision: Long,
    ): ObjectResponse

    companion object {
        const val REVISION_HEADER = "X-Last-Known-Revision"
    }
}
