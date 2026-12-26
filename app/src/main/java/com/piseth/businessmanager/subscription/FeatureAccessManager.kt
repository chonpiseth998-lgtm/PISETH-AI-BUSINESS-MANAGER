package com.piseth.businessmanager.subscription

object FeatureAccessManager {

    /**
     * Get the current user's subscription plan.
     */
    fun getCurrentPlan(): SubscriptionPlan {
        return SubscriptionManager.getCurrentPlan()
    }

    /**
     * Check whether a feature is available.
     */
    fun hasFeature(feature: PlanFeature): Boolean {
        return SubscriptionManager.isFeatureAvailable(feature)
    }

    /**
     * Check customer creation limit.
     */
    fun canAddCustomer(currentCustomerCount: Int): Boolean {
        if (currentCustomerCount < 0) return false

        val plan = getCurrentPlan()

        if (!hasFeature(PlanFeature.CUSTOMER_MANAGEMENT)) {
            return false
        }

        return plan.maxCustomers < 0 ||
            currentCustomerCount < plan.maxCustomers
    }

    /**
     * Check monthly record limit.
     */
    fun canAddMonthlyRecord(currentRecordCount: Int): Boolean {
        if (currentRecordCount < 0) return false

        val plan = getCurrentPlan()

        if (!hasFeature(PlanFeature.INCOME_EXPENSE)) {
            return false
        }

        return plan.maxMonthlyRecords < 0 ||
            currentRecordCount < plan.maxMonthlyRecords
    }

    /**
     * Check monthly AI chat limit.
     */
    fun canUseAIChat(currentMonthlyChatCount: Int): Boolean {
        if (currentMonthlyChatCount < 0) return false

        val plan = getCurrentPlan()

        if (!hasFeature(PlanFeature.AI_CHAT)) {
            return false
        }

        return plan.maxAiChatsPerMonth < 0 ||
            currentMonthlyChatCount < plan.maxAiChatsPerMonth
    }

    /**
     * Get a readable message when access is denied.
     */
    fun getAccessMessage(feature: PlanFeature): String {
        return if (hasFeature(feature)) {
            "Access granted."
        } else {
            "មុខងារនេះត្រូវការ Subscription Plan ខ្ពស់ជាងនេះ។ សូម Upgrade Plan។"
        }
    }

    /**
     * Get current plan name.
     */
    fun getCurrentPlanName(): String {
        return getCurrentPlan().name
    }

    /**
     * Check whether the current subscription is active.
     */
    fun isSubscriptionActive(): Boolean {
        return SubscriptionManager.isActive()
    }
}
