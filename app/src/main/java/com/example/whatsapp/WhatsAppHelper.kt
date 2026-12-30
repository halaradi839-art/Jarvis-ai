package com.example.whatsapp

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log

private const val TAG = "WhatsAppHelper"
const val WHATSAPP_PACKAGE = "com.whatsapp"
const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"

object WhatsAppHelper {

    fun isWhatsAppInstalled(context: Context): Boolean {
        val pm = context.packageManager
        return isPackageInstalled(pm, WHATSAPP_PACKAGE) || isPackageInstalled(pm, WHATSAPP_BUSINESS_PACKAGE)
    }

    private fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean {
        return try {
            pm.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun installedWhatsAppPackage(context: Context): String? {
        val pm = context.packageManager
        return when {
            isPackageInstalled(pm, WHATSAPP_PACKAGE) -> WHATSAPP_PACKAGE
            isPackageInstalled(pm, WHATSAPP_BUSINESS_PACKAGE) -> WHATSAPP_BUSINESS_PACKAGE
            else -> null
        }
    }

    /**
     * Checks whether the user granted Notification Access to [WhatsAppBridgeService]
     * in Android Settings so it can read incoming WhatsApp messages and send AI replies
     * through WhatsApp's official notification reply action.
     */
    fun isNotificationAccessEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        val flat = ComponentName(context, WhatsAppBridgeService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(flat, ignoreCase = true) }
    }

    fun openNotificationAccessSettings(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to open notification listener settings", e)
            false
        }
    }

    /**
     * Opens a real WhatsApp chat using https://wa.me/<digits> (for example, a user's
     * own WhatsApp Business bot number or Meta AI number).
     */
    fun openWhatsAppChat(context: Context, phoneNumber: String): Boolean {
        val digits = phoneNumber.filter { it.isDigit() }
        if (digits.length < 7) return false
        val uri = Uri.parse("https://wa.me/$digits")
        val targetPkg = installedWhatsAppPackage(context)
        return try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (targetPkg != null) setPackage(targetPkg)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            try {
                val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                true
            } catch (e2: Exception) {
                Log.w(TAG, "Unable to open WhatsApp chat", e2)
                false
            }
        }
    }

    /**
     * Shares a Jarvis AI reply straight into WhatsApp (with chooser fallback).
     */
    fun shareReplyToWhatsApp(context: Context, message: String): Boolean {
        if (message.isBlank()) return false
        val targetPkg = installedWhatsAppPackage(context)
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (targetPkg != null) setPackage(targetPkg)
            }
            context.startActivity(
                if (targetPkg != null) intent
                else Intent.createChooser(intent, "Send AI reply").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to share reply to WhatsApp", e)
            false
        }
    }
}
