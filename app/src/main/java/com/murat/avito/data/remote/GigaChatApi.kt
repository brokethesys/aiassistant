package com.murat.avito.data.remote

import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url

interface GigaChatApi {

    @FormUrlEncoded
    @POST
    suspend fun fetchToken(
        @Url url: String,
        @Header("Authorization") authorization: String,
        @Header("RqUID") requestUid: String,
        @Header("Content-Type") contentType: String = "application/x-www-form-urlencoded",
        @Header("Accept") accept: String = "application/json",
        @Field("scope") scope: String
    ): TokenResponse

    @POST
    suspend fun chatCompletion(
        @Url url: String,
        @Header("Authorization") authorization: String,
        @Header("Accept") accept: String = "application/json",
        @Body body: ChatCompletionRequest
    ): ChatCompletionResponse
}
