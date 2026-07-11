package com.example.data.billing

/**
 * A purchasable Plantia Premium plan.
 *
 * [productId] is the identifier you will create in the Google Play Console
 * (subscription base-plan id, or a one-time product id for the lifetime plan).
 * The [priceLabel] here is a display fallback — in production the *live,
 * localized* price is fetched from Play Billing (`ProductDetails`) so amounts and
 * currencies are always correct per country and never hard-coded.
 */
data class PremiumPlan(
    val id: String,
    val productId: String,
    val title: String,
    val priceLabel: String,
    val periodLabel: String,
    val perMonthLabel: String?,
    val savingsLabel: String?,
    val isBestValue: Boolean,
    val isLifetime: Boolean,
    val trialDays: Int
)

/**
 * Launch pricing catalog (EUR reference values).
 *
 * Strategy: the monthly price is a deliberately high *anchor*, the annual plan is
 * the value driver (shown per-month with the saving spelled out), and a lifetime
 * option captures high-intent buyers who dislike subscriptions. This mirrors what
 * top plant apps (PictureThis, PlantIn) do and maximizes annual conversion.
 */
object PlantiaBilling {
    val plans: List<PremiumPlan> = listOf(
        PremiumPlan(
            id = "monthly",
            productId = "plantia_premium_monthly",
            title = "Mensuel",
            priceLabel = "5,99 €",
            periodLabel = "par mois",
            perMonthLabel = null,
            savingsLabel = null,
            isBestValue = false,
            isLifetime = false,
            trialDays = 7
        ),
        PremiumPlan(
            id = "annual",
            productId = "plantia_premium_annual",
            title = "Annuel",
            priceLabel = "29,99 €",
            periodLabel = "par an",
            perMonthLabel = "2,50 €/mois",
            savingsLabel = "−58 %",
            isBestValue = true,
            isLifetime = false,
            trialDays = 7
        ),
        PremiumPlan(
            id = "lifetime",
            productId = "plantia_premium_lifetime",
            title = "À vie",
            priceLabel = "89,99 €",
            periodLabel = "paiement unique",
            perMonthLabel = "Payez une seule fois",
            savingsLabel = null,
            isBestValue = false,
            isLifetime = true,
            trialDays = 0
        )
    )

    val defaultPlan: PremiumPlan get() = plans.first { it.isBestValue }

    fun byId(id: String): PremiumPlan = plans.firstOrNull { it.id == id } ?: defaultPlan
}

/**
 * Abstraction over the purchase flow so the UI never touches a billing SDK
 * directly. The current [SimulatedBillingManager] grants entitlement locally for
 * development; a `PlayBillingManager` (Google Play Billing Library) can be dropped
 * in for production without changing any screen. See the notes in PremiumScreen.
 */
interface BillingManager {
    suspend fun purchase(plan: PremiumPlan): Result<Boolean>
    suspend fun restorePurchases(): Result<Boolean>
}

/** Development stand-in: pretends every purchase succeeds. */
class SimulatedBillingManager : BillingManager {
    override suspend fun purchase(plan: PremiumPlan): Result<Boolean> = Result.success(true)
    override suspend fun restorePurchases(): Result<Boolean> = Result.success(false)
}
