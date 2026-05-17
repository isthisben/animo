package com.animo.nfc

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Wraps Android's NfcAdapter into a tiny event bus so the Compose UI can
 * collect tag-scan events. One instance per Activity.
 *
 * Two paths feed the same flow:
 *   - foregroundDispatch: when the app is open and resumed
 *   - handleIntent: cold start via the NFC intent filter on MainActivity
 *
 * Output is the tag UID as a lowercase hex string. The repository decides
 * what (if anything) it means.
 */
class NfcLogManager(activity: Activity) {

    private val adapter: NfcAdapter? = NfcAdapter.getDefaultAdapter(activity)

    /** True if the device has NFC hardware AND the user has it on. */
    val available: Boolean get() = adapter?.isEnabled == true

    /** True if the device has NFC hardware at all (might be off). */
    val hasHardware: Boolean get() = adapter != null

    private val _scans = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val scans: SharedFlow<String> = _scans.asSharedFlow()

    /**
     * Call from Activity.onResume. Intercepts ALL NFC events while the
     * activity is foregrounded so they don't trigger the chooser dialog.
     */
    fun enableForegroundDispatch(activity: Activity) {
        val a = adapter ?: return
        val intent = Intent(activity, activity.javaClass).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val flags = PendingIntent.FLAG_MUTABLE  // required since API 31
        val pi = PendingIntent.getActivity(activity, 0, intent, flags)
        // null filters + tech list = catch every tag
        a.enableForegroundDispatch(activity, pi, null, null)
    }

    /** Call from Activity.onPause. */
    fun disableForegroundDispatch(activity: Activity) {
        adapter?.disableForegroundDispatch(activity)
    }

    /**
     * Pull the tag UID out of an NFC intent and emit it. Safe to call with
     * any Intent — non-NFC intents are ignored.
     */
    fun handleIntent(intent: Intent) {
        val action = intent.action ?: return
        val isNfc = action == NfcAdapter.ACTION_TAG_DISCOVERED ||
                action == NfcAdapter.ACTION_NDEF_DISCOVERED ||
                action == NfcAdapter.ACTION_TECH_DISCOVERED
        if (!isNfc) return

        val tag: Tag? = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
        }
        val id = tag?.id ?: intent.getByteArrayExtra(NfcAdapter.EXTRA_ID) ?: return
        val uid = id.joinToString("") { "%02x".format(it) }
        _scans.tryEmit(uid)
    }
}

/** Foreground intent filters that match every NFC tag the OS recognises. */
@Suppress("unused")
val ALL_NFC_FILTERS: Array<IntentFilter> = arrayOf(
    IntentFilter(NfcAdapter.ACTION_TAG_DISCOVERED),
    IntentFilter(NfcAdapter.ACTION_NDEF_DISCOVERED),
    IntentFilter(NfcAdapter.ACTION_TECH_DISCOVERED),
)
