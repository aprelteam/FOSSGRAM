package com.android.billingclient.api;

import android.app.Activity;
import android.content.Context;

/**
 * FOSS stub of the Google Play Billing client. It never connects to Google Play
 * and always reports {@link BillingResponseCode#BILLING_UNAVAILABLE}, which makes
 * Telegram fall back to its own invoice based payments.
 */
public class BillingClient {

    public static final class ProductType {
        public static final String INAPP = "inapp";
        public static final String SUBS = "subs";
    }

    public static final class BillingResponseCode {
        public static final int SERVICE_TIMEOUT = -3;
        public static final int FEATURE_NOT_SUPPORTED = -2;
        public static final int SERVICE_DISCONNECTED = -1;
        public static final int OK = 0;
        public static final int USER_CANCELED = 1;
        public static final int SERVICE_UNAVAILABLE = 2;
        public static final int BILLING_UNAVAILABLE = 3;
        public static final int ITEM_UNAVAILABLE = 4;
        public static final int DEVELOPER_ERROR = 5;
        public static final int ERROR = 6;
        public static final int ITEM_ALREADY_OWNED = 7;
        public static final int ITEM_NOT_OWNED = 8;
        public static final int NETWORK_ERROR = 12;
    }

    private static final BillingResult UNAVAILABLE = BillingResult.newBuilder()
            .setResponseCode(BillingResponseCode.BILLING_UNAVAILABLE)
            .setDebugMessage("Google Play Billing is not available in the FOSS build")
            .build();

    private final PurchasesUpdatedListener purchasesUpdatedListener;

    private BillingClient(PurchasesUpdatedListener listener) {
        this.purchasesUpdatedListener = listener;
    }

    public static Builder newBuilder(Context context) {
        return new Builder();
    }

    public boolean isReady() {
        return false;
    }

    public void startConnection(BillingClientStateListener listener) {
        if (listener != null) {
            listener.onBillingSetupFinished(UNAVAILABLE);
        }
    }

    public void endConnection() {
    }

    public BillingResult launchBillingFlow(Activity activity, BillingFlowParams params) {
        return UNAVAILABLE;
    }

    public void queryProductDetailsAsync(QueryProductDetailsParams params, ProductDetailsResponseListener listener) {
        if (listener != null) {
            listener.onProductDetailsResponse(UNAVAILABLE, new ProductDetailsResult(null));
        }
    }

    public void queryPurchasesAsync(QueryPurchasesParams params, PurchasesResponseListener listener) {
        if (listener != null) {
            listener.onQueryPurchasesResponse(UNAVAILABLE, new java.util.ArrayList<>());
        }
    }

    public void consumeAsync(ConsumeParams params, ConsumeResponseListener listener) {
        if (listener != null) {
            listener.onConsumeResponse(UNAVAILABLE, params == null ? null : params.getPurchaseToken());
        }
    }

    public static final class Builder {
        private PurchasesUpdatedListener listener;

        public Builder setListener(PurchasesUpdatedListener listener) {
            this.listener = listener;
            return this;
        }

        public Builder enablePendingPurchases(PendingPurchasesParams params) {
            return this;
        }

        public BillingClient build() {
            return new BillingClient(listener);
        }
    }
}
