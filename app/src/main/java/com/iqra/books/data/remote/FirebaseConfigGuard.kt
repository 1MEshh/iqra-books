package com.iqra.books.data.remote

import com.google.firebase.FirebaseApp

object FirebaseConfigGuard {
    private const val PLACEHOLDER_PROJECT_ID = "iqra-placeholder-setup"

    fun isConfigured(): Boolean {
        return try {
            val projectId = FirebaseApp.getInstance().options.projectId
            !projectId.isNullOrBlank() && projectId != PLACEHOLDER_PROJECT_ID
        } catch (_: Exception) {
            false
        }
    }
}
