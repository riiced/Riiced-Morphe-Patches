package app.riiced.patches.hillclimb.billing

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import app.riiced.patches.hillclimb.shared.Constants.COMPATIBILITY_HILLCLIMB
import app.riiced.patches.hillclimb.shared.HCR_EXTENSION
import app.riiced.patches.hillclimb.shared.hookMethodStart
import app.riiced.patches.hillclimb.toggle.hillClimbModTogglePatch

// The \$ escape keeps Kotlin from treating "$IapItem" as a string template.
private const val BILLING_HANDLE = "Lcom/fingersoft/billing/NewBillingHandle;"
private const val IAP_ITEM = "Lcom/fingersoft/billing/NewBillingHandle\$IapItem;"
private const val IAP_STORE = "Lcom/fingersoft/game/InAppPurchaseStore;"

/**
 * Hill Climb Racing — Free Store
 *
 * StartPurchase(productId) is the single entry point for every store item. While the mod is on
 * we look the item up in NewBillingHandle.mIaps (fallback: mPopupIaps), grant its contents via
 * InAppPurchaseStore and mark the product as processed, instead of opening Google Play billing.
 * Products that are in neither map fall through to the normal purchase flow.
 *
 * The grant block mirrors NewBillingHandle.handleSuccessOfTheConsume and deliberately omits
 * the ad-free purchase flag.
 *
 * Field types of mIaps / mPopupIaps / mainActivity are read from the dex at patch time, so a
 * wrong assumption fails patching with a message instead of a runtime NoSuchFieldError.
 * The injected code uses v0..v2 only (dead at method entry); the helper adds registers if needed.
 */
@Suppress("unused")
val hillClimbFreeStorePatch = bytecodePatch(
    name = "Hill Climb Racing Free Store",
    description = "Everything in the store is free — coins, gems, paints and bundles are added instantly with no Google Play payment.",
    default = true
) {
    compatibleWith(COMPATIBILITY_HILLCLIMB)
    dependsOn(hillClimbModTogglePatch)

    execute {
        val billingClass = StartPurchaseFingerprint.classDef as MutableClass

        fun fieldType(name: String): String =
            billingClass.fields.firstOrNull { it.name == name }?.type
                ?: throw PatchException("NewBillingHandle.$name not found - is the APK really version 1.75.0?")

        val iapsType = fieldType("mIaps")
        val popupIapsType = fieldType("mPopupIaps")
        val activityType = fieldType("mainActivity")

        hookMethodStart(
            method = StartPurchaseFingerprint.method,
            classDef = billingClass,
            neededLocals = 3,
            smali = """
                invoke-static {}, $HCR_EXTENSION->isEnabled()Z
                move-result v0
                if-eqz v0, :real_purchase
                iget-object v0, p0, $BILLING_HANDLE->mIaps:$iapsType
                invoke-interface {v0, p1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;
                move-result-object v0
                check-cast v0, $IAP_ITEM
                if-nez v0, :grant
                iget-object v0, p0, $BILLING_HANDLE->mPopupIaps:$popupIapsType
                invoke-interface {v0, p1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;
                move-result-object v0
                check-cast v0, $IAP_ITEM
                if-eqz v0, :real_purchase
                :grant
                iget-object v1, p0, $BILLING_HANDLE->mainActivity:$activityType
                iget v2, v0, $IAP_ITEM->coins:I
                invoke-static {v1, v2}, $IAP_STORE->addCoins(Landroid/content/Context;I)V
                iget v2, v0, $IAP_ITEM->gems:I
                invoke-static {v1, v2}, $IAP_STORE->addGems(Landroid/content/Context;I)V
                iget v2, v0, $IAP_ITEM->paints:I
                invoke-static {v1, v2}, $IAP_STORE->addPaints(Landroid/content/Context;I)V
                iget v2, v0, $IAP_ITEM->adskips:I
                invoke-static {v1, v2}, $IAP_STORE->addAdSkips(Landroid/content/Context;I)V
                iget v2, v0, $IAP_ITEM->bundle:I
                invoke-static {v1, v2}, $IAP_STORE->setBundle(Landroid/content/Context;I)V
                invoke-static {v1, p1}, $IAP_STORE->markAsProcessed(Landroid/content/Context;Ljava/lang/String;)V
                return-void
                :real_purchase
                nop
            """.trimIndent()
        )
    }
}
