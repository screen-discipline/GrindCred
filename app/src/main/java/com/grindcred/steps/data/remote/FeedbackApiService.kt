package com.grindcred.steps.data.remote

import com.grindcred.steps.utils.constants.AppConstants
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

interface FeedbackApiService {

    @FormUrlEncoded
    @POST("formResponse")
    suspend fun submitFeedback(
        @Field(AppConstants.ENTRY_CHECKBOXES) experience: List<String>,
        @Field(AppConstants.ENTRY_MESSAGE) message: String,
        @Field(AppConstants.ENTRY_RATING) rating: String,
        @Field(AppConstants.ENTRY_APP_VERSION) appVersion: String,
        @Field(AppConstants.ENTRY_DEVICE) device: String
    ): Response<Unit>
}
