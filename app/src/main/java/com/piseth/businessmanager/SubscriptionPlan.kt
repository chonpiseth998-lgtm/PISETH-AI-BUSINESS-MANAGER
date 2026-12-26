
package com.piseth.businessmanager.subscription

enum class PlanTier {
    BASIC,
    PROFESSIONAL,
    PREMIUM
}

enum class PlanFeature {
    INCOME_EXPENSE,
    CUSTOMER_MANAGEMENT,
    DEBT_MANAGEMENT,
    BASIC_REPORTS,
    AI_ADVISOR,
    AI_CHAT,
    FINANCIAL_INTELLIGENCE,
    FINANCIAL_FORECAST,
    BACKUP_RESTORE,
    ADVANCED_REPORTS,
    PRIORITY_SUPPORT
}

data class SubscriptionPlan(
    val tier: PlanTier,
    val name: String,
    val description: String,
    val monthlyPrice: Double?,
    val maxCustomers: Int,
    val maxMonthlyRecords: Int,
    val maxAiChatsPerMonth: Int,
    val features: Set<PlanFeature>
) {
    fun hasFeature(feature: PlanFeature): Boolean {
        return feature in features
    }

    fun isUnlimited(value: Int): Boolean {
        return value < 0
    }
}

object PlanCatalog {

    val BASIC = SubscriptionPlan(
        tier = PlanTier.BASIC,
        name = "Basic",
        description = "For small businesses",
        monthlyPrice = null,
        maxCustomers = 20,
        maxMonthlyRecords = 100,
        maxAiChatsPerMonth = 0,
        features = setOf(
            PlanFeature.INCOME_EXPENSE,
            PlanFeature.CUSTOMER_MANAGEMENT,
            PlanFeature.DEBT_MANAGEMENT,
            PlanFeature.BASIC_REPORTS
        )
    )

    val PROFESSIONAL = SubscriptionPlan(
        tier = PlanTier.PROFESSIONAL,
        name = "Professional",
        description = "For growing businesses",
        monthlyPrice = null,
        maxCustomers = 200,
        maxMonthlyRecords = 1000,
        maxAiChatsPerMonth = 100,
        features = setOf(
            PlanFeature.INCOME_EXPENSE,
            PlanFeature.CUSTOMER_MANAGEMENT,
            PlanFeature.DEBT_MANAGEMENT,
            PlanFeature.BASIC_REPORTS,
            PlanFeature.AI_ADVISOR,
            PlanFeature.AI_CHAT,
            PlanFeature.FINANCIAL_INTELLIGENCE,
            PlanFeature.FINANCIAL_FORECAST,
            PlanFeature.BACKUP_RESTORE
        )
    )

    val PREMIUM = SubscriptionPlan(
        tier = PlanTier.PREMIUM,
        name = "Premium",
        description = "Complete business management",
        monthlyPrice = null,
        maxCustomers = -1,
        maxMonthlyRecords = -1,
        maxAiChatsPerMonth = -1,
        features = PlanFeature.values().toSet()
    )

    val allPlans = listOf(
        BASIC,
        PROFESSIONAL,
        PREMIUM
    )

    fun getPlan(tier: PlanTier): SubscriptionPlan {
        return allPlans.first { it.tier == tier }
    }
}
