package com.example.voice

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.PhoneAccount
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.util.Log
import com.example.data.AiPersona

private const val TAG = "TelecomCallManager"
private const val CALL_PROVIDER_ACCOUNT_ID = "jarvis_ai_phone_provider"
private const val SELF_MANAGED_ACCOUNT_ID = "jarvis_ai_self_managed"

class TelecomCallManager(private val context: Context) {

    private val telecomManager: TelecomManager? =
        context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager

    private val componentName = ComponentName(context, JarvisConnectionService::class.java)

    val callProviderHandle: PhoneAccountHandle =
        PhoneAccountHandle(componentName, CALL_PROVIDER_ACCOUNT_ID)

    private val selfManagedHandle: PhoneAccountHandle =
        PhoneAccountHandle(componentName, SELF_MANAGED_ACCOUNT_ID)

    init {
        registerAccounts(AiPersona.DEFAULT_COUNTRY_CODE)
    }

    fun updateCountryCode(countryCode: String) {
        registerAccounts(countryCode)
    }

    private fun registerAccounts(countryCode: String) {
        val tm = telecomManager ?: return
        val jarvisAddress = AiPersona.JARVIS.formattedCallerNumber(countryCode)
        try {
            // 1. System-managed Calling Account (appears in Phone app -> Calling Accounts!)
            val providerAccount = PhoneAccount.builder(callProviderHandle, "Jarvis Reborn Network")
                .setCapabilities(PhoneAccount.CAPABILITY_CALL_PROVIDER)
                .addSupportedUriScheme(PhoneAccount.SCHEME_TEL)
                .setAddress(Uri.parse("tel:$jarvisAddress"))
                .setShortDescription("Call or receive global AI voice calls from Jarvis, Friday, Edith, Dum-E, Karen & Veronica in your Phone app")
                .build()
            tm.registerPhoneAccount(providerAccount)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to register call provider PhoneAccount", e)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                // 2. Self-managed fallback account (works without manual Phone settings toggle)
                val selfAccount = PhoneAccount.builder(selfManagedHandle, "Jarvis Reborn Direct")
                    .setCapabilities(PhoneAccount.CAPABILITY_SELF_MANAGED)
                    .addSupportedUriScheme(PhoneAccount.SCHEME_TEL)
                    .setShortDescription("Direct holographic AI voice calls")
                    .build()
                tm.registerPhoneAccount(selfAccount)
            } catch (e: Exception) {
                Log.w(TAG, "Unable to register self-managed PhoneAccount", e)
            }
        }
    }

    fun isPhoneAppAccountEnabled(): Boolean {
        val tm = telecomManager ?: return false
        return try {
            val account = tm.getPhoneAccount(callProviderHandle)
            account?.isEnabled == true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Triggers a real incoming call through the Android Telecom framework.
     * If the user enabled "Jarvis Reborn Network" in Phone -> Calling Accounts,
     * the native Android Phone app incoming call screen pops up with the AI's
     * name and phone number! Returns true if handed off to the native Phone UI.
     */
    fun placeIncomingTelecomCall(
        persona: AiPersona,
        topic: String,
        countryCode: String = AiPersona.DEFAULT_COUNTRY_CODE
    ): Boolean {
        val tm = telecomManager ?: return false
        val formattedNumber = persona.formattedCallerNumber(countryCode)
        val extras = Bundle().apply {
            putParcelable(TelecomManager.EXTRA_INCOMING_CALL_ADDRESS, Uri.parse("tel:$formattedNumber"))
            putString(EXTRA_PERSONA_NAME, persona.name)
            putString(EXTRA_CALLER_NUMBER, formattedNumber)
            putString(EXTRA_CALL_TOPIC, topic)
        }

        // Prefer the native Phone app call-provider account if enabled
        if (isPhoneAppAccountEnabled()) {
            return try {
                tm.addNewIncomingCall(callProviderHandle, extras)
                Log.d(TAG, "Placed native Phone-app incoming call from ${persona.displayName} ($formattedNumber)")
                true
            } catch (e: Exception) {
                Log.w(TAG, "addNewIncomingCall(provider) failed", e)
                false
            }
        }

        // Otherwise register with self-managed Telecom so Bluetooth/OS know about the call
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                tm.addNewIncomingCall(selfManagedHandle, extras)
                Log.d(TAG, "Registered self-managed Telecom call from ${persona.displayName}")
            } catch (e: Exception) {
                Log.w(TAG, "addNewIncomingCall(self-managed) skipped: ${e.message}")
            }
        }
        return false
    }

    fun openCallingAccountSettings(): Boolean {
        return try {
            val intent = Intent(TelecomManager.ACTION_CHANGE_PHONE_ACCOUNTS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to open Phone calling account settings", e)
            false
        }
    }
}
