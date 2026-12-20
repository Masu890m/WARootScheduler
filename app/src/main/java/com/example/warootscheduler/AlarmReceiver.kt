package com.example.warootscheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import java.net.URLEncoder

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val msgId = intent.getLongExtra(EXTRA_MSG_ID, -1L)
        if (msgId <= 0) return

        val msg = MessageStore.getById(context, msgId) ?: return
        if (msg.status != "PENDING") return

        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "WARootScheduler::SendWakeLock"
        )
        wakeLock.acquire(30_000L)

        try {
            if (msg.useRootWake) {
                val pin = if (MessageStore.isPinUnlockEnabled(context)) MessageStore.getUnlockPin(context) else null
                RootHelper.wakeDevice(pin)
                Thread.sleep(800)
            }

            MessageStore.updateStatus(context, msg.id, "RUNNING")
            MessageStore.setActiveJobId(context, msg.id)

            val waPackage = resolveWhatsAppPackage(context)
            if (waPackage == null) {
                MessageStore.updateStatus(context, msg.id, "FAILED")
                MessageStore.setActiveJobId(context, null)
                return
            }

            val hasImage = !msg.imageUri.isNullOrBlank()
            if (hasImage) {
                val imgUri = Uri.parse(msg.imageUri)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/*"
                    setPackage(waPackage)
                    putExtra(Intent.EXTRA_STREAM, imgUri)
                    if (msg.message.isNotBlank()) {
                        putExtra(Intent.EXTRA_TEXT, msg.message)
                    }
                    if (!msg.isGroup) {
                        val cleanNumber = msg.target.replace(Regex("[^0-9]"), "")
                        putExtra("jid", "$cleanNumber@s.whatsapp.net")
                    }
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(sendIntent)
            } else if (msg.isGroup) {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(waPackage)
                launchIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                context.startActivity(launchIntent)
            } else {
                val cleanNumber = msg.target.replace(Regex("[^0-9]"), "")
                val encodedText = URLEncoder.encode(msg.message, "UTF-8")
                val uri = Uri.parse("https://api.whatsapp.com/send?phone=$cleanNumber&text=$encodedText")
                val chatIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage(waPackage)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chatIntent)
            }
        } catch (_: Exception) {
            MessageStore.updateStatus(context, msg.id, "FAILED")
            MessageStore.setActiveJobId(context, null)
        } finally {
            if (wakeLock.isHeld) {
                wakeLock.release()
            }
        }
    }

    private fun resolveWhatsAppPackage(context: Context): String? {
        val candidates = listOf("com.whatsapp", "com.whatsapp.w4b")
        return candidates.firstOrNull { pkg ->
            try {
                context.packageManager.getPackageInfo(pkg, 0)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    companion object {
        const val EXTRA_MSG_ID = "extra_msg_id"
    }
}
