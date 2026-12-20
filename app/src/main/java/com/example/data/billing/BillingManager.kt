package com.example.data.billing

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Planned Premium features kept disabled in the free release until
 * Google Play Billing Library (or RevenueCat) is enabled post-production approval.
 */
enum class PremiumFeature {
    ADVANCED_OFFLINE_FILTERS,
    UNLIMITED_FAVORITES,
    PRIORITY_DATA_PACKS,
    CUSTOM_ROUTE_EXPORT
}

data class PremiumPlan(
    val productId: String,
    val title: String,
    val description: String,
    val formattedPrice: String,
    val billingPeriodIso: String
)

sealed interface BillingConnectionState {
    data object NotConfigured : BillingConnectionState
    data object Connecting : BillingConnectionState
    data object Ready : BillingConnectionState
    data class Error(val message: String) : BillingConnectionState
}

data class EntitlementState(
    val isPremium: Boolean = false,
    val activeProductId: String? = null,
    val connectionState: BillingConnectionState = BillingConnectionState.NotConfigured
)

/**
 * Modular contract so the UI and ViewModels stay decoupled from any specific
 * billing provider (Google Play Billing Library v7+ or RevenueCat).
 */
interface SubscriptionRepository {
    val entitlementState: StateFlow<EntitlementState>
    val availablePlans: StateFlow<List<PremiumPlan>>

    suspend fun startConnection()
    suspend fun refreshEntitlements()
    suspend fun launchPurchaseFlow(productId: String): Result<Unit>
    suspend fun restorePurchases(): Result<Boolean>
    fun hasAccess(feature: PremiumFeature): Boolean
}

/**
 * Zero-dependency placeholder implementation shipped in the free build.
 * Keeps every free feature unlocked without affecting runtime behavior or APK size.
 */
class BillingManagerPlaceholder : SubscriptionRepository {
    private val _entitlementState = MutableStateFlow(EntitlementState())
    override val entitlementState: StateFlow<EntitlementState> = _entitlementState.asStateFlow()

    private val _availablePlans = MutableStateFlow(
        listOf(
            PremiumPlan(
                productId = PRODUCT_MONTHLY,
                title = "WCBul Plus (Aylık)",
                description = "Gelişmiş çevrimdışı filtreler ve sınırsız favori listeleri.",
                formattedPrice = "—",
                billingPeriodIso = "P1M"
            ),
            PremiumPlan(
                productId = PRODUCT_YEARLY,
                title = "WCBul Plus (Yıllık)",
                description = "Tüm Premium özelliklere yıllık indirimli erişim.",
                formattedPrice = "—",
                billingPeriodIso = "P1Y"
            )
        )
    )
    override val availablePlans: StateFlow<List<PremiumPlan>> = _availablePlans.asStateFlow()

    override suspend fun startConnection() {
        // TODO(post-production): Initialize BillingClient.newBuilder(context)
        //  or Purchases.configure(PurchasesConfiguration.Builder(...)).
        _entitlementState.value = EntitlementState(
            isPremium = false,
            connectionState = BillingConnectionState.NotConfigured
        )
    }

    override suspend fun refreshEntitlements() {
        // TODO(post-production): Query active subscriptions from Google Play Billing.
    }

    override suspend fun launchPurchaseFlow(productId: String): Result<Unit> {
        return Result.failure(
            UnsupportedOperationException("Abonelik sistemi henüz aktif değil (ürün: $productId).")
        )
    }

    override suspend fun restorePurchases(): Result<Boolean> {
        return Result.success(false)
    }

    override fun hasAccess(feature: PremiumFeature): Boolean {
        // Free release remains unaffected until monetization is enabled after Production approval.
        return false
    }

    companion object {
        const val PRODUCT_MONTHLY = "wcbul_plus_monthly"
        const val PRODUCT_YEARLY = "wcbul_plus_yearly"
    }
}
