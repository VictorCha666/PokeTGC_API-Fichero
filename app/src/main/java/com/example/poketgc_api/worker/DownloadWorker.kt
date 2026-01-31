package com.example.poketgc_api.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.poketgc_api.utils.saveImageToGallery

class DownloadWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val imageUrl = inputData.getString("IMAGE_URL") ?: return Result.failure()
        val fileName = inputData.getString("FILE_NAME") ?: return Result.failure()

        return try {
            saveImageToGallery(applicationContext, imageUrl, fileName)
            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }
}