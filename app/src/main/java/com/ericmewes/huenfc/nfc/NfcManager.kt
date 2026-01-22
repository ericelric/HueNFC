package com.ericmewes.huenfc.nfc

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.util.Log

class NfcManager {

    companion object {
        private const val MIME_TYPE = "application/com.ericmewes.huenfc"
    }

    fun getTagId(tag: Tag): String {
        return tag.id.joinToString(" ") { "%02X".format(it) }
    }

    fun isTagFormatted(tag: Tag): Boolean {
        val ndef = Ndef.get(tag) ?: return false
        try {
            ndef.connect()
            val message = ndef.cachedNdefMessage ?: ndef.ndefMessage
            if (message != null) {
                for (record in message.records) {
                    if (record.tnf == NdefRecord.TNF_MIME_MEDIA &&
                        String(record.type) == MIME_TYPE
                    ) {
                        return true
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("NfcManager", "Error checking tag format", e)
        } finally {
            try { ndef.close() } catch (_: Exception) {}
        }
        return false
    }

    fun writeAppTag(tag: Tag, packageName: String): Result<Unit> {
        val ndef = Ndef.get(tag) ?: return Result.failure(Exception("Tag is not NDEF compatible"))

        return try {
            val mimeRecord = NdefRecord.createMime(MIME_TYPE, "hue-trigger".toByteArray())
            val aarRecord = NdefRecord.createApplicationRecord(packageName)
            val message = NdefMessage(arrayOf(mimeRecord, aarRecord))

            ndef.connect()
            ndef.writeNdefMessage(message)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("NfcManager", "Write failed", e)
            Result.failure(e)
        } finally {
            try { ndef.close() } catch (_: Exception) {}
        }
    }
}
