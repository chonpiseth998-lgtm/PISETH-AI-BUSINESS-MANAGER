
package com.piseth.businessmanager.subscription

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

    private var subscription = UserSubscription()

    fun getSubscription(): UserSubscription {
        refreshStatus()
        return subscription
    }

    fun getCurrentPlan(): SubscriptionPlan {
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

        return true
    }

    fun renewSubscription(
        durationDays: Int
    ): Boolean {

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

        return true
    }

    fun cancelSubscription() {
        subscription = UserSubscription()
    }

    fun getRemainingDays(): Long {
        refreshStatus()

        val expiry = subscription.expiryDate ?: return 0L
        val remaining = expiry - System.currentTimeMillis()

        if (remaining <= 0L) return 0L

        return (remaining + 86_399_999L) /
            86_400_000L
    }

    private fun refreshStatus() {
        val expiry = subscription.expiryDate ?: return

        if (System.currentTimeMillis() >= expiry) {
            subscription = subscription.copy(
                status = SubscriptionStatus.EXPIRED
            )
        }
    }
}

