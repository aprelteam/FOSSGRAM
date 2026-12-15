package com.android.billingclient.api;

import java.util.ArrayList;
import java.util.List;

public final class ProductDetails {
    private final String productId;
    private final List<SubscriptionOfferDetails> subscriptionOfferDetails;
    private final OneTimePurchaseOfferDetails oneTimePurchaseOfferDetails;

    public ProductDetails(String productId, List<SubscriptionOfferDetails> subscriptionOfferDetails, OneTimePurchaseOfferDetails oneTimePurchaseOfferDetails) {
        this.productId = productId;
        this.subscriptionOfferDetails = subscriptionOfferDetails == null ? new ArrayList<>() : subscriptionOfferDetails;
        this.oneTimePurchaseOfferDetails = oneTimePurchaseOfferDetails;
    }

    public String getProductId() {
        return productId;
    }

    public List<SubscriptionOfferDetails> getSubscriptionOfferDetails() {
        return subscriptionOfferDetails;
    }

    public OneTimePurchaseOfferDetails getOneTimePurchaseOfferDetails() {
        return oneTimePurchaseOfferDetails;
    }

    public static final class OneTimePurchaseOfferDetails {
        private final long priceAmountMicros;
        private final String priceCurrencyCode;
        private final String formattedPrice;

        public OneTimePurchaseOfferDetails(long priceAmountMicros, String priceCurrencyCode) {
            this(priceAmountMicros, priceCurrencyCode, "");
        }

        public OneTimePurchaseOfferDetails(long priceAmountMicros, String priceCurrencyCode, String formattedPrice) {
            this.priceAmountMicros = priceAmountMicros;
            this.priceCurrencyCode = priceCurrencyCode;
            this.formattedPrice = formattedPrice == null ? "" : formattedPrice;
        }

        public long getPriceAmountMicros() {
            return priceAmountMicros;
        }

        public String getPriceCurrencyCode() {
            return priceCurrencyCode;
        }

        public String getFormattedPrice() {
            return formattedPrice;
        }
    }

    public static final class SubscriptionOfferDetails {
        private final PricingPhases pricingPhases;
        private final String offerToken;

        public SubscriptionOfferDetails(PricingPhases pricingPhases) {
            this(pricingPhases, "");
        }

        public SubscriptionOfferDetails(PricingPhases pricingPhases, String offerToken) {
            this.pricingPhases = pricingPhases == null ? new PricingPhases(new ArrayList<>()) : pricingPhases;
            this.offerToken = offerToken == null ? "" : offerToken;
        }

        public PricingPhases getPricingPhases() {
            return pricingPhases;
        }

        public String getOfferToken() {
            return offerToken;
        }
    }

    public static final class PricingPhases {
        private final List<PricingPhase> pricingPhaseList;

        public PricingPhases(List<PricingPhase> pricingPhaseList) {
            this.pricingPhaseList = pricingPhaseList == null ? new ArrayList<>() : pricingPhaseList;
        }

        public List<PricingPhase> getPricingPhaseList() {
            return pricingPhaseList;
        }
    }

    public static final class PricingPhase {
        private final long priceAmountMicros;
        private final String priceCurrencyCode;
        private final String billingPeriod;
        private final String formattedPrice;

        public PricingPhase(long priceAmountMicros, String priceCurrencyCode) {
            this(priceAmountMicros, priceCurrencyCode, "P1M", "");
        }

        public PricingPhase(long priceAmountMicros, String priceCurrencyCode, String billingPeriod, String formattedPrice) {
            this.priceAmountMicros = priceAmountMicros;
            this.priceCurrencyCode = priceCurrencyCode;
            this.billingPeriod = billingPeriod == null ? "" : billingPeriod;
            this.formattedPrice = formattedPrice == null ? "" : formattedPrice;
        }

        public long getPriceAmountMicros() {
            return priceAmountMicros;
        }

        public String getPriceCurrencyCode() {
            return priceCurrencyCode;
        }

        public String getBillingPeriod() {
            return billingPeriod;
        }

        public String getFormattedPrice() {
            return formattedPrice;
        }
    }
}
