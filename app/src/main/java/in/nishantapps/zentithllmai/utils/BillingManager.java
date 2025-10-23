package in.nishantapps.zentithllmai.utils;

import android.app.Activity;
import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public class BillingManager implements PurchasesUpdatedListener {

    private static final String TAG = "BillingManager";
    public static final String PRODUCT_ID_PREMIUM_FONTS = "premium_fonts_pack";

    private BillingClient billingClient;
    private final Context context;
    private ProductDetails productDetails;
    private PurchaseListener purchaseListener;
    private boolean isPremiumUnlocked = false;

    public interface PurchaseListener {
        void onPurchaseSuccess();
        void onPurchaseFailed(String error);
        void onPurchaseCancelled();
    }

    public BillingManager(Context context) {
        this.context = context.getApplicationContext();
        setupBillingClient();
    }

    private void setupBillingClient() {
        // Build the BillingClient.Builder first so we can attempt multiple enablePendingPurchases
        // invocation strategies depending on the bundled billing library version.
        BillingClient.Builder builder = BillingClient.newBuilder(context)
                .setListener(this)
                .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()); // Default call; may fail on older libs

        boolean pendingEnabled = false;

        // Strategy 1: try calling the no-arg enablePendingPurchases() reflectively (works for newer libs)
        try {
            Method noArg = builder.getClass().getMethod("enablePendingPurchases");
            noArg.invoke(builder);
            pendingEnabled = true;
            Log.d(TAG, "Enabled pending purchases via no-arg enablePendingPurchases()");
        } catch (NoSuchMethodException ignored) {
            // fallthrough to strategy 2
        } catch (Exception e) {
            Log.w(TAG, "enablePendingPurchases() no-arg invocation failed: " + e.getMessage());
        }

        // Strategy 2: fall back to the overload that takes PendingPurchasesParams and try to opt-in
        if (!pendingEnabled) {
            try {
                Class<?> ppClass = Class.forName("com.android.billingclient.api.PendingPurchasesParams");
                Method newBuilder = ppClass.getMethod("newBuilder");
                Object ppBuilder = newBuilder.invoke(null);

                // Try to find a boolean setter on the builder that likely opts-in for one-time pending purchases.
                Method[] methods = ppBuilder.getClass().getMethods();
                boolean setterCalled = false;
                for (Method m : methods) {
                    if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == boolean.class) {
                        String name = m.getName().toLowerCase();
                        if (name.contains("one") || name.contains("onetime") || name.contains("support") || name.contains("pending")) {
                            try {
                                m.invoke(ppBuilder, true);
                                setterCalled = true;
                                Log.d(TAG, "Called PendingPurchasesParams.Builder." + m.getName() + "(true)");
                                break;
                            } catch (Exception ignored) {
                                // continue searching
                            }
                        }
                    }
                }

                // Build params and call the overload
                Method buildMethod = ppBuilder.getClass().getMethod("build");
                Object ppParams = buildMethod.invoke(ppBuilder);
                Method enableWithParam = builder.getClass().getMethod("enablePendingPurchases", ppClass);
                enableWithParam.invoke(builder, ppParams);
                pendingEnabled = true;
                Log.d(TAG, "Enabled pending purchases via enablePendingPurchases(PendingPurchasesParams)");
            } catch (Exception e) {
                Log.e(TAG, "Failed to enable pending purchases reflectively: " + e.getMessage());
            }
        }

        // If we couldn't enable pending purchases, still attempt to build the client; the library may
        // throw at runtime if it's required. We try to be resilient across billing versions.
        billingClient = builder.build();

        connectToBilling();
    }

    private void connectToBilling() {
        billingClient.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(@NonNull BillingResult billingResult) {
                if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                    Log.d(TAG, "Billing client connected");
                    queryProductDetails();
                    checkPurchases();
                } else {
                    Log.e(TAG, "Billing setup failed: " + billingResult.getDebugMessage());
                }
            }

            @Override
            public void onBillingServiceDisconnected() {
                Log.w(TAG, "Billing service disconnected");
                // Try to reconnect
                connectToBilling();
            }
        });
    }

    private void queryProductDetails() {
        List<QueryProductDetailsParams.Product> productList = new ArrayList<>();
        productList.add(
                QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRODUCT_ID_PREMIUM_FONTS)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
        );

        QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
                .setProductList(productList)
                .build();

        // Some versions of the BillingClient deliver a wrapper result object; extract the list from it.
        billingClient.queryProductDetailsAsync(params, (billingResult, result) -> {
            if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                List<ProductDetails> productDetailsList = result.getProductDetailsList();
                if (!productDetailsList.isEmpty()) {
                    productDetails = productDetailsList.get(0);
                    Log.d(TAG, "Product details loaded: " + productDetails.getName());
                    return;
                }
            }
            Log.e(TAG, "Failed to query product details: " + billingResult.getDebugMessage());
        });
    }

    public void checkPurchases() {
        if (!billingClient.isReady()) {
            Log.w(TAG, "Billing client not ready");
            return;
        }

        QueryPurchasesParams params = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build();

        billingClient.queryPurchasesAsync(params, (billingResult, purchases) -> {
            if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                isPremiumUnlocked = false;
                for (Purchase purchase : purchases) {
                    if (purchase.getProducts().contains(PRODUCT_ID_PREMIUM_FONTS) &&
                            purchase.getPurchaseState() == Purchase.PurchaseState.PURCHASED) {
                        isPremiumUnlocked = true;
                        savePurchaseStatus();
                        Log.d(TAG, "Premium fonts already purchased");
                        break;
                    }
                }
            } else {
                Log.e(TAG, "Query purchases failed: " + billingResult.getDebugMessage());
            }
        });
    }

    public void launchPurchaseFlow(Activity activity, PurchaseListener listener) {
        this.purchaseListener = listener;

        if (productDetails == null) {
            if (listener != null) {
                listener.onPurchaseFailed("Product not available");
            }
            return;
        }

        List<BillingFlowParams.ProductDetailsParams> productDetailsParamsList = new ArrayList<>();
        productDetailsParamsList.add(
                BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(productDetails)
                        .build()
        );

        BillingFlowParams billingFlowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(productDetailsParamsList)
                .build();

        BillingResult billingResult = billingClient.launchBillingFlow(activity, billingFlowParams);

        if (billingResult.getResponseCode() != BillingClient.BillingResponseCode.OK) {
            Log.e(TAG, "Failed to launch billing flow: " + billingResult.getDebugMessage());
            if (listener != null) {
                listener.onPurchaseFailed(billingResult.getDebugMessage());
            }
        }
    }

    @Override
    public void onPurchasesUpdated(@NonNull BillingResult billingResult, List<Purchase> purchases) {
        if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (Purchase purchase : purchases) {
                handlePurchase(purchase);
            }
        } else if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.USER_CANCELED) {
            Log.d(TAG, "Purchase cancelled by user");
            if (purchaseListener != null) {
                purchaseListener.onPurchaseCancelled();
            }
        } else {
            Log.e(TAG, "Purchase failed: " + billingResult.getDebugMessage());
            if (purchaseListener != null) {
                purchaseListener.onPurchaseFailed(billingResult.getDebugMessage());
            }
        }
    }

    private void handlePurchase(Purchase purchase) {
        if (purchase.getPurchaseState() == Purchase.PurchaseState.PURCHASED) {
            if (purchase.getProducts().contains(PRODUCT_ID_PREMIUM_FONTS)) {
                isPremiumUnlocked = true;
                savePurchaseStatus();
                Log.d(TAG, "Premium fonts purchased successfully");

                if (purchaseListener != null) {
                    purchaseListener.onPurchaseSuccess();
                }
            }
        }
    }

    private void savePurchaseStatus() {
        context.getSharedPreferences("billing_prefs", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("premium_fonts_unlocked", true)
                .apply();
    }

    public boolean isPremiumUnlocked() {
        if (!isPremiumUnlocked) {
            isPremiumUnlocked = context.getSharedPreferences("billing_prefs", Context.MODE_PRIVATE)
                    .getBoolean("premium_fonts_unlocked", false);
        }
        return isPremiumUnlocked;
    }

    public String getPrice() {
        if (productDetails != null && productDetails.getOneTimePurchaseOfferDetails() != null) {
            return productDetails.getOneTimePurchaseOfferDetails().getFormattedPrice();
        }
        return "$2.99"; // Default price
    }

    public void destroy() {
        if (billingClient != null) {
            billingClient.endConnection();
        }
    }
}
