package world.voidkin.app.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.os.Build

enum class NfcHardwareState(val label: String) {
    UNSUPPORTED("NFC unavailable on this device"),
    DISABLED("NFC is turned off in system settings"),
    READY("NFC Ready"),
    ARMED("NFC Armed — hold near Seeker or tag")
}

object NfcPaymentController {

    fun getHardwareState(context: Context, isArmed: Boolean): NfcHardwareState {
        val adapter = NfcAdapter.getDefaultAdapter(context) ?: return NfcHardwareState.UNSUPPORTED
        if (!adapter.isEnabled) return NfcHardwareState.DISABLED
        return if (isArmed) NfcHardwareState.ARMED else NfcHardwareState.READY
    }

    fun enableReaderModeForWriteOrRead(
        activity: Activity,
        uriToWrite: String?,
        onUriRead: (String) -> Unit,
        onTagWritten: (Result<Unit>) -> Unit
    ) {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
        if (!adapter.isEnabled) return
        val flags = NfcAdapter.FLAG_READER_NFC_A or
            NfcAdapter.FLAG_READER_NFC_B or
            NfcAdapter.FLAG_READER_NFC_F or
            NfcAdapter.FLAG_READER_NFC_V
        runCatching {
            adapter.enableReaderMode(activity, { tag: Tag ->
                if (!uriToWrite.isNullOrBlank()) {
                    val result = writeSolanaPayUriToTag(tag, uriToWrite)
                    activity.runOnUiThread { onTagWritten(result) }
                } else {
                    val readUri = readSolanaPayUriFromTag(tag)
                    if (!readUri.isNullOrBlank()) {
                        activity.runOnUiThread { onUriRead(readUri) }
                    }
                }
            }, flags, null)
        }
    }

    fun disableReaderMode(activity: Activity) {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
        runCatching { adapter.disableReaderMode(activity) }
    }

    fun extractUriFromIntent(intent: Intent?): String? {
        if (intent == null) return null
        intent.dataString?.takeIf { it.startsWith("solana:", ignoreCase = true) }?.let { return it }
        if (intent.action == NfcAdapter.ACTION_NDEF_DISCOVERED) {
            val messages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, NdefMessage::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)?.mapNotNull { it as? NdefMessage }?.toTypedArray()
            }
            messages?.forEach { msg ->
                msg.records.forEach { rec ->
                    rec.toUri()?.toString()?.takeIf { it.startsWith("solana:", ignoreCase = true) }?.let {
                        return it
                    }
                }
            }
        }
        return null
    }

    private fun readSolanaPayUriFromTag(tag: Tag): String? {
        val ndef = Ndef.get(tag) ?: return null
        return runCatching {
            ndef.connect()
            val msg = ndef.ndefMessage ?: ndef.cachedNdefMessage
            val uri = msg?.records?.firstNotNullOfOrNull { it.toUri()?.toString() }
            ndef.close()
            uri
        }.getOrNull()
    }

    private fun writeSolanaPayUriToTag(tag: Tag, uri: String): Result<Unit> {
        val message = NdefMessage(arrayOf(NdefRecord.createUri(uri)))
        return runCatching {
            val ndef = Ndef.get(tag)
            if (ndef != null) {
                ndef.connect()
                if (!ndef.isWritable) error("NFC tag is read-only")
                if (ndef.maxSize < message.toByteArray().size) error("NFC tag storage too small")
                ndef.writeNdefMessage(message)
                ndef.close()
            } else {
                val formatable = NdefFormatable.get(tag)
                    ?: error("Tag does not support NDEF")
                formatable.connect()
                formatable.format(message)
                formatable.close()
            }
        }
    }
}
