package com.deezerwake.app.data.local.datastore

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences("deezer_wake_prefs", Context.MODE_PRIVATE)
    }

    fun saveUserId(userId: Long) {
        prefs.edit().putLong(KEY_USER_ID, userId).apply()
    }

    fun getUserId(): Long? {
        val id = prefs.getLong(KEY_USER_ID, -1L)
        return if (id == -1L) null else id
    }

    fun saveUserProfile(id: Long, name: String, pictureUrl: String?) {
        prefs.edit()
            .putLong(KEY_USER_ID, id)
            .putString(KEY_USER_NAME, name)
            .putString(KEY_USER_PICTURE_URL, pictureUrl)
            .apply()
    }

    fun getUserName(): String? = prefs.getString(KEY_USER_NAME, null)

    fun getUserPictureUrl(): String? = prefs.getString(KEY_USER_PICTURE_URL, null)

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    fun isLoggedIn(): Boolean = getUserId() != null

    private companion object {
        const val KEY_USER_ID = "user_id"
        const val KEY_USER_NAME = "user_name"
        const val KEY_USER_PICTURE_URL = "user_picture_url"
    }
}
