package com.grindcred.steps.data.repository

import com.grindcred.steps.data.remote.FeedbackApiService
import com.grindcred.steps.utils.constants.AppConstants
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class FeedbackRepository {

    private val apiService: FeedbackApiService by lazy {
        Retrofit.Builder()
            .baseUrl(AppConstants.FEEDBACK_FORM_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FeedbackApiService::class.java)
    }

    suspend fun submitFeedback(
        experience: List<String>,
        message: String,
        rating: Int,
        appVersion: String,
        device: String
    ): Result<Unit> {
        return try {
            val response = apiService.submitFeedback(
                experience = experience,
                message = message,
                rating = rating.toString(),
                appVersion = appVersion,
                device = device
            )
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Submission failed with code: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
