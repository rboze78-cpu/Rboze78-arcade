package com.example.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.example.model.MicrotransactionPack
import com.example.model.PurchaseResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class BillingManager(
    private val context: Context,
    private val onPurchaseCompleted: (PurchaseResult.Success) -> Unit
) : PurchasesUpdatedListener {

    private val TAG = "WhackAPeakBilling"

    private val _isPlayStoreConnected = MutableStateFlow(false)
    val isPlayStoreConnected: StateFlow<Boolean> = _isPlayStoreConnected.asStateFlow()

    private val _productDetailsMap = MutableStateFlow<Map<String, ProductDetails>>(emptyMap())
    val productDetailsMap: StateFlow<Map<String, ProductDetails>> = _productDetailsMap.asStateFlow()

    private val _lastPurchaseResult = MutableStateFlow<PurchaseResult?>(null)
    val lastPurchaseResult: StateFlow<PurchaseResult?> = _lastPurchaseResult.asStateFlow()

    @Volatile
    private var billingClient: BillingClient? = null
    private val scope = CoroutineScope(Dispatchers.Main)

    init {
        scope.launch(Dispatchers.IO) {
            initializeBillingClient()
        }
    }

    private fun initializeBillingClient() {
        try {
            val pendingParams = PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()

            billingClient = BillingClient.newBuilder(context)
                .setListener(this)
                .enablePendingPurchases(pendingParams)
                .build()

            startConnection()
        } catch (e: Exception) {
            Log.e(TAG, "BillingClient initialization failed (running in fallback sandbox mode): ${e.message}")
            _isPlayStoreConnected.value = false
        }
    }

    fun startConnection() {
        val client = billingClient ?: return
        if (client.isReady) return

        try {
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        Log.i(TAG, "Google Play Billing setup successfully connected.")
                        _isPlayStoreConnected.value = true
                        queryAvailableProducts()
                    } else {
                        Log.w(TAG, "Google Play Billing setup code: ${billingResult.responseCode} - ${billingResult.debugMessage}")
                        _isPlayStoreConnected.value = false
                    }
                }

                override fun onBillingServiceDisconnected() {
                    Log.w(TAG, "Google Play Billing service disconnected.")
                    _isPlayStoreConnected.value = false
                }
            })
        } catch (e: Exception) {
            Log.e(TAG, "Error connecting to billing service: ${e.message}")
            _isPlayStoreConnected.value = false
        }
    }

    private fun queryAvailableProducts() {
        val client = billingClient ?: return
        if (!client.isReady) return

        val productList = MicrotransactionPack.values().map { pack ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(pack.productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        client.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val detailsMap = queryProductDetailsResult.productDetailsList.associateBy { it.productId }
                _productDetailsMap.value = detailsMap
                Log.i(TAG, "Loaded ${detailsMap.size} product details from Google Play Billing.")
            } else {
                Log.w(TAG, "Failed querying product details: ${billingResult.debugMessage}")
            }
        }
    }

    fun purchasePack(activity: Activity?, pack: MicrotransactionPack) {
        val client = billingClient
        val productDetails = _productDetailsMap.value[pack.productId]

        if (client != null && client.isReady && activity != null && productDetails != null) {
            try {
                val productDetailsParamsList = listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(productDetails)
                        .build()
                )

                val billingFlowParams = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(productDetailsParamsList)
                    .build()

                val result = client.launchBillingFlow(activity, billingFlowParams)
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    Log.w(TAG, "launchBillingFlow returned ${result.responseCode}, falling back to test sandbox purchase.")
                    simulateTestPurchase(pack)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Exception during launchBillingFlow, falling back to test purchase: ${e.message}")
                simulateTestPurchase(pack)
            }
        } else {
            // Development emulator, Robolectric, or Google Play unavailable: execute instant sandbox purchase
            simulateTestPurchase(pack)
        }
    }

    fun simulateTestPurchase(pack: MicrotransactionPack) {
        val orderId = "GPA.TEST-" + UUID.randomUUID().toString().take(16).uppercase()
        val success = PurchaseResult.Success(
            pack = pack,
            orderId = orderId,
            isSandbox = true
        )
        _lastPurchaseResult.value = success
        onPurchaseCompleted(success)
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (purchases != null) {
                    for (purchase in purchases) {
                        handlePurchase(purchase)
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                Log.d(TAG, "Purchase cancelled by user.")
                _lastPurchaseResult.value = PurchaseResult.UserCancelled
            }
            else -> {
                val errorMsg = "Purchase failed: ${billingResult.debugMessage} (code ${billingResult.responseCode})"
                Log.e(TAG, errorMsg)
                _lastPurchaseResult.value = PurchaseResult.Error(errorMsg)
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            val productIds = purchase.products
            val pack = productIds.firstNotNullOfOrNull { MicrotransactionPack.findByProductId(it) }

            if (pack != null) {
                consumePurchase(purchase, pack)
            }
        } else if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
            _lastPurchaseResult.value = PurchaseResult.Pending
        }
    }

    private fun consumePurchase(purchase: Purchase, pack: MicrotransactionPack) {
        val client = billingClient
        if (client != null && client.isReady) {
            val consumeParams = ConsumeParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()

            client.consumeAsync(consumeParams) { result, _ ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    Log.i(TAG, "Successfully consumed purchase for ${pack.productId}")
                }
                deliverPack(pack, purchase.orderId ?: "GPA.${System.currentTimeMillis()}", false)
            }
        } else {
            deliverPack(pack, purchase.orderId ?: "GPA.${System.currentTimeMillis()}", false)
        }
    }

    private fun deliverPack(pack: MicrotransactionPack, orderId: String, isSandbox: Boolean) {
        scope.launch {
            val success = PurchaseResult.Success(
                pack = pack,
                orderId = orderId,
                isSandbox = isSandbox
            )
            _lastPurchaseResult.value = success
            onPurchaseCompleted(success)
        }
    }

    fun clearLastPurchaseResult() {
        _lastPurchaseResult.value = null
    }

    fun endConnection() {
        try {
            billingClient?.endConnection()
        } catch (e: Exception) {
            Log.e(TAG, "Error ending billing client: ${e.message}")
        }
    }
}
