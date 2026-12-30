package com.syzygyhub.example.showcase.services

import android.content.Context
import com.syzygy.services.persistence.SecureStorageProvider
import com.syzygy.services.persistence.SharedPreferencesStorageProvider
import kotlinx.coroutines.CancellationException
import java.io.File

/** Where the "Storage" and "Files" entries keep what you save in them. */
class ShowcaseStorage(context: Context) {
    val plain = SharedPreferencesStorageProvider(context, "showcase.storage")
    val secure = SecureStorageProvider(context, SECURE_NAME)
    val folder = File(context.cacheDir, "showcase")

    /** Called at sign-out. Each part is cleared even if another one fails. */
    suspend fun clear() {
        listOf<suspend () -> Unit>(plain::clear, secure::clear, { folder.deleteRecursively() }).forEach { clear ->
            try {
                clear()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Only sample values are left behind.
            }
        }
    }

    companion object {
        /** `data_extraction_rules.xml` keeps this file out of backups and transfers. */
        const val SECURE_NAME = "showcase.secure"
    }
}
