
package com.piseth.businessmanager.subscription

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import java.time.Instant
import java.time.OffsetDateTime
import java.util.Calendar
import java.util.Locale

enum class SubscriptionStatus {
    ACTIVE,
    EXPIRED,
    FREE
}

data class UserSubscription(
    val planTier: PlanTier = PlanTier.BASIC,
    val status: SubscriptionStatus = SubscriptionStatus.FREE,
    val licenseKey: String? = null,
    val startDate: Long = System.currentTimeMillis(),
    val expiryDate: Long? = null
)

object SubscriptionManager {

    private const val PREF_NAME = "piseth_subscription"
    private const val KEY_ALIAS = "piseth_license_encryption_key"

    private const val PREF_PLAN = "plan"
    private const val PREF_STATUS = "status"
    private const val PREF_START = "start_date"
    private const val PREF_EXPIRY = "expiry_date"
    private const val PREF_LICENSE = "encrypted_license"

    // AI Chat monthly usage
    private const val PREF_AI_CHAT_USAGE = "ai_chat_monthly_usage"
    private const val PREF_AI_CHAT_MONTH = "ai_chat_usage_month"

    private var subscription = UserSubscription()
    private var preferences: SharedPreferences? = null
    private var initialized = false

    @Synchronized
    fun initialize(context: Context) {
        if (initialized) return

        preferences = context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

        val prefs = preferences ?: return

        val plan = try {
            PlanTier.valueOf(
                prefs.getString(PREF_PLAN, "BASIC") ?: "BASIC"
            )
        } catch (_: Exception) {
            PlanTier.BASIC
        }

        val status = try {
            SubscriptionStatus.valueOf(
                prefs.getString(PREF_STATUS, "FREE") ?: "FREE"
            )
        } catch (_: Exception) {
            SubscriptionStatus.FREE
        }

        val encryptedKey = prefs.getString(PREF_LICENSE, null)
        val licenseKey = encryptedKey?.let {
            decryptLicenseKey(it)
        }

        subscription = UserSubscription(
            planTier = plan,
            status = status,
            licenseKey = licenseKey,
            startDate = prefs.getLong(
                PREF_START,
                System.currentTimeMillis()
            ),
            expiryDate = if (prefs.contains(PREF_EXPIRY)) {
                prefs.getLong(PREF_EXPIRY, 0L)
            } else {
                null
            }
        )

        initialized = true
        refreshStatus()
        saveSubscription()

        refreshMonthlyAIChatUsage()
    }

    fun getSubscription(): UserSubscription {
        refreshStatus()
        return subscription
    }

    fun getCurrentPlan(): SubscriptionPlan {
        refreshStatus()
        return PlanCatalog.getPlan(subscription.planTier)
    }

    fun getStatus(): SubscriptionStatus {
        refreshStatus()
        return subscription.status
    }

    fun isActive(): Boolean {
        refreshStatus()
        return subscription.status == SubscriptionStatus.ACTIVE
    }

    fun isFeatureAvailable(feature: PlanFeature): Boolean {
        refreshStatus()

        return when (subscription.status) {
            SubscriptionStatus.FREE ->
                PlanCatalog.BASIC.hasFeature(feature)

            SubscriptionStatus.ACTIVE ->
                getCurrentPlan().hasFeature(feature)

            SubscriptionStatus.EXPIRED ->
                PlanCatalog.BASIC.hasFeature(feature)
        }
    }

    // -----------------------------------------
    // AI CHAT MONTHLY USAGE MANAGEMENT
    // -----------------------------------------

    private fun getCurrentMonthKey(): String {
        val calendar = Calendar.getInstance()

        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1

        return String.format(
            Locale.US,
            "%04d-%02d",
            year,
            month
        )
    }

    @Synchronized
    private fun refreshMonthlyAIChatUsage() {
        val prefs = preferences ?: return

        val currentMonth = getCurrentMonthKey()
        val savedMonth = prefs.getString(
            PREF_AI_CHAT_MONTH,
            ""
        )

        if (savedMonth != currentMonth) {
            prefs.edit()
                .putString(PREF_AI_CHAT_MONTH, currentMonth)
                .putInt(PREF_AI_CHAT_USAGE, 0)
                .apply()
        }
    }

    @Synchronized
    fun getMonthlyAIChatUsage(): Int {
        refreshMonthlyAIChatUsage()

        return preferences?.getInt(
            PREF_AI_CHAT_USAGE,
            0
        ) ?: 0
    }

    fun getMonthlyAIChatLimit(): Int {
        refreshStatus()
        return getCurrentPlan().maxAiChatsPerMonth
    }

    fun getRemainingAIChats(): Int {
        val limit = getMonthlyAIChatLimit()

        // -1 means unlimited
        if (limit < 0) return -1

        val remaining = limit - getMonthlyAIChatUsage()

        return maxOf(0, remaining)
    }

    fun canUseAIChat(): Boolean {
        refreshStatus()

        if (!isFeatureAvailable(PlanFeature.AI_CHAT)) {
            return false
        }

        val limit = getMonthlyAIChatLimit()

        // Unlimited plan
        if (limit < 0) return true

        return getMonthlyAIChatUsage() < limit
    }

    /**
     * Call this only after an AI Chat request succeeds.
     * Returns false when the monthly limit has been reached.
     */
    @Synchronized
    fun recordSuccessfulAIChat(): Boolean {
        if (!canUseAIChat()) return false

        refreshMonthlyAIChatUsage()

        val prefs = preferences ?: return false

        val currentUsage = prefs.getInt(
            PREF_AI_CHAT_USAGE,
            0
        )

        val limit = getMonthlyAIChatLimit()

        if (limit >= 0 && currentUsage >= limit) {
            return false
        }

        prefs.edit()
            .putInt(
                PREF_AI_CHAT_USAGE,
                currentUsage + 1
            )
            .apply()

        return true
    }

    fun getAIChatUsageMessage(): String {
        val used = getMonthlyAIChatUsage()
        val limit = getMonthlyAIChatLimit()

        return if (limit < 0) {
            "AI Chat Usage: $used / Unlimited"
        } else {
            "AI Chat Usage: $used / $limit"
        }
    }

    // -----------------------------------------
    // LICENSE MANAGEMENT
    // -----------------------------------------

    fun activateLicense(
        planTier: PlanTier,
        licenseKey: String,
        durationDays: Int
    ): Boolean {

        if (licenseKey.isBlank()) return false
        if (durationDays <= 0) return false
        if (planTier == PlanTier.BASIC) return false

        val now = System.currentTimeMillis()
        val durationMillis = durationDays.toLong() *
            24L * 60L * 60L * 1000L

        subscription = UserSubscription(
            planTier = planTier,
            status = SubscriptionStatus.ACTIVE,
            licenseKey = licenseKey.trim(),
            startDate = now,
            expiryDate = now + durationMillis
        )

        saveSubscription()
        return true
    }

    fun updateFromApi(
        context: Context,
        licenseKey: String,
        response: LicenseApiResult
    ): Boolean {

        if (!response.success || licenseKey.isBlank()) {
            return false
        }

        initialize(context)

        val planTier = try {
            PlanTier.valueOf(response.plan.uppercase())
        } catch (_: Exception) {
            return false
        }

        if (planTier == PlanTier.BASIC) return false

        val expiry = response.expiresAt?.let {
            parseServerDate(it)
        } ?: return false

        val start = response.activatedAt?.let {
            parseServerDate(it)
        } ?: System.currentTimeMillis()

        val active = response.status.equals(
            "active",
            ignoreCase = true
        ) && expiry > System.currentTimeMillis()

        subscription = UserSubscription(
            planTier = planTier,
            status = if (active) {
                SubscriptionStatus.ACTIVE
            } else {
                SubscriptionStatus.EXPIRED
            },
            licenseKey = licenseKey.trim(),
            startDate = start,
            expiryDate = expiry
        )

        saveSubscription()
        return true
    }

    fun getSavedLicenseKey(): String? {
        return subscription.licenseKey
    }

    fun renewSubscription(durationDays: Int): Boolean {
        if (durationDays <= 0) return false

        refreshStatus()

        if (subscription.planTier == PlanTier.BASIC) {
            return false
        }

        val now = System.currentTimeMillis()
        val currentExpiry = subscription.expiryDate ?: now
        val baseDate = maxOf(now, currentExpiry)

        val durationMillis = durationDays.toLong() *
            24L * 60L * 60L * 1000L

        subscription = subscription.copy(
            status = SubscriptionStatus.ACTIVE,
            startDate = now,
            expiryDate = baseDate + durationMillis
        )

        saveSubscription()
        return true
    }

    fun cancelSubscription() {
        subscription = UserSubscription()

        preferences?.edit()
            ?.clear()
            ?.apply()
    }

    fun getRemainingDays(): Long {
        refreshStatus()

        val expiry = subscription.expiryDate ?: return 0L
        val remaining = expiry - System.currentTimeMillis()

        if (remaining <= 0L) return 0L

        return (remaining + 86_399_999L) / 86_400_000L
    }

    private fun refreshStatus() {
        val expiry = subscription.expiryDate ?: return

        if (System.currentTimeMillis() >= expiry &&
            subscription.status != SubscriptionStatus.EXPIRED
        ) {
            subscription = subscription.copy(
                status = SubscriptionStatus.EXPIRED
            )
            saveSubscription()
        }
    }

    private fun saveSubscription() {
        val prefs = preferences ?: return

        val encryptedKey = subscription.licenseKey?.let {
            encryptLicenseKey(it)
        }

        prefs.edit()
            .putString(PREF_PLAN, subscription.planTier.name)
            .putString(PREF_STATUS, subscription.status.name)
            .putLong(PREF_START, subscription.startDate)
            .putString(PREF_LICENSE, encryptedKey)
            .apply()

        if (subscription.expiryDate != null) {
            prefs.edit()
                .putLong(PREF_EXPIRY, subscription.expiryDate)
                .apply()
        } else {
            prefs.edit()
                .remove(PREF_EXPIRY)
                .apply()
        }
    }

    private fun parseServerDate(value: String): Long? {
        return try {
            OffsetDateTime.parse(value).toInstant().toEpochMilli()
        } catch (_: Exception) {
            try {
                Instant.parse(value).toEpochMilli()
            } catch (_: Exception) {
                null
            }
        }
    }

    // -----------------------------------------
    // ANDROID KEYSTORE ENCRYPTION
    // -----------------------------------------

    private fun getEncryptionKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)

        val existingKey = keyStore.getKey(KEY_ALIAS, null)

        if (existingKey is SecretKey) {
            return existingKey
        }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        val specification = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or
                KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setRandomizedEncryptionRequired(true)
            .build()

        generator.init(specification)
        return generator.generateKey()
    }

    private fun encryptLicenseKey(value: String): String? {
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")

            cipher.init(
                Cipher.ENCRYPT_MODE,
                getEncryptionKey()
            )

            val encrypted = cipher.doFinal(
                value.toByteArray(Charsets.UTF_8)
            )

            val combined = cipher.iv + encrypted

            Base64.encodeToString(
                combined,
                Base64.NO_WRAP
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun decryptLicenseKey(value: String): String? {
        return try {
            val combined = Base64.decode(
                value,
                Base64.NO_WRAP
            )

            val iv = combined.copyOfRange(0, 12)
            val encrypted = combined.copyOfRange(
                12,
                combined.size
            )

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")

            cipher.init(
                Cipher.DECRYPT_MODE,
                getEncryptionKey(),
                GCMParameterSpec(128, iv)
            )

            String(
                cipher.doFinal(encrypted),
                Charsets.UTF_8
            )
        } catch (_: Exception) {
            null
        }
    }
}
