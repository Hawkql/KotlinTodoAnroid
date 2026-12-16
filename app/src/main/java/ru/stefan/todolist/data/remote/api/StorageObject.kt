package ru.stefan.todolist.data.remote.api

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class StorageObject(
    @SerializedName("id") val id: String,
    @SerializedName("payload") val payload: JsonElement,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("changed_at") val changedAt: Long,
    @SerializedName("last_updated_by") val lastUpdatedBy: String,
)

data class ObjectsResponse(
    @SerializedName("objects") val objects: List<StorageObject>,
    @SerializedName("revision") val revision: Long,
)

data class ObjectResponse(
    @SerializedName("object") val item: StorageObject,
    @SerializedName("revision") val revision: Long,
)
