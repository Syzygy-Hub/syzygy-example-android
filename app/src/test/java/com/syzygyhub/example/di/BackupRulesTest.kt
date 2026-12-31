package com.syzygyhub.example.di

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.syzygyhub.example.R
import com.syzygyhub.example.showcase.services.ShowcaseStorage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
class BackupRulesTest {
    @Test
    fun `no secure storage file is backed up or moved to another device`() {
        val excluded = mutableMapOf<String, MutableSet<String>>()
        val xml = ApplicationProvider.getApplicationContext<Context>().resources.getXml(R.xml.data_extraction_rules)
        var section = ""
        while (xml.next() != XmlPullParser.END_DOCUMENT) {
            if (xml.eventType != XmlPullParser.START_TAG) continue
            if (xml.name == "exclude") {
                excluded.getOrPut(section) { mutableSetOf() } += xml.getAttributeValue(null, "path")
            } else {
                section = xml.name
            }
        }
        // The first name is the default of `SecureStorageProvider`.
        val files =
            listOf(
                "com.syzygy.services.secure",
                AppPlatform.DEMO_STORAGE_NAME,
                AppPlatform.KEY_STORAGE_NAME,
                ShowcaseStorage.SECURE_NAME,
            )
                .map { "$it.xml" }
                .toSet()
        assertEquals(mapOf("cloud-backup" to files, "device-transfer" to files), excluded)
    }
}
