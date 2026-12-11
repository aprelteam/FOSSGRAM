package com.android.billingclient.api;

import java.util.ArrayList;
import java.util.List;

public final class BillingFlowParams {
    private BillingFlowParams() {
    }

    public static Builder newBuilder() {
        return new Builder();
    }

    public static final class Builder {
        private String obfuscatedAccountId;
        private String obfuscatedProfileId;
        private List<ProductDetailsParams> productDetailsParamsList = new ArrayList<>();
        private SubscriptionUpdateParams subscriptionUpdateParams;

        public Builder setObfuscatedAccountId(String obfuscatedAccountId) {
            this.obfuscatedAccountId = obfuscatedAccountId;
            return this;
        }

        public Builder setObfuscatedProfileId(String obfuscatedProfileId) {
            this.obfuscatedProfileId = obfuscatedProfileId;
            return this;
        }

        public Builder setProductDetailsParamsList(List<ProductDetailsParams> productDetailsParamsList) {
            this.productDetailsParamsList = productDetailsParamsList;
            return this;
        }

        public Builder setSubscriptionUpdateParams(SubscriptionUpdateParams subscriptionUpdateParams) {
            this.subscriptionUpdateParams = subscriptionUpdateParams;
            return this;
        }

        public BillingFlowParams build() {
            return new BillingFlowParams();
        }
    }

    public static final class ProductDetailsParams {
        private final ProductDetails productDetails;

        private ProductDetailsParams(ProductDetails productDetails) {
            this.productDetails = productDetails;
        }

        /** Mirrors the internal accessor used by Telegram's upstream code. */
        public ProductDetails zza() {
            return productDetails;
        }

        public ProductDetails getProductDetails() {
            return productDetails;
        }

        public static Builder newBuilder() {
            return new Builder();
        }

        public static final class Builder {
            private ProductDetails productDetails;
            private String offerToken;

            public Builder setProductDetails(ProductDetails productDetails) {
                this.productDetails = productDetails;
                return this;
            }

            public Builder setOfferToken(String offerToken) {
                this.offerToken = offerToken;
                return this;
            }

            public ProductDetailsParams build() {
                return new ProductDetailsParams(productDetails);
            }
        }
    }

    public static final class SubscriptionUpdateParams {
        public enum ReplacementMode {
            UNKNOWN_REPLACEMENT_MODE,
            CHARGE_FULL_PRICE,
            CHARGE_PRORATED_PRICE,
            WITHOUT_PRORATION,
            CHARGE_FULL_PRICE_WITHOUT_PRORATION
        }

        private SubscriptionUpdateParams() {
        }

        public static Builder newBuilder() {
            return new Builder();
        }

        public static final class Builder {
            private String oldPurchaseToken;
            private ReplacementMode replacementMode = ReplacementMode.UNKNOWN_REPLACEMENT_MODE;

            public Builder setOldPurchaseToken(String oldPurchaseToken) {
                this.oldPurchaseToken = oldPurchaseToken;
                return this;
            }

            public Builder setSubscriptionReplacementMode(ReplacementMode replacementMode) {
                this.replacementMode = replacementMode;
                return this;
            }

            public SubscriptionUpdateParams build() {
                return new SubscriptionUpdateParams();
            }
        }
    }
}
