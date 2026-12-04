package com.android.billingclient.api;

/**
 * FOSS stub of the Google Play Billing API.
 *
 * The Telegram-FOSS build does not ship Google Play Billing; all purchases go
 * through Telegram's own invoice flow. These classes only exist so that the
 * upstream code (which is kept in sync with Telegram-Android) still compiles.
 * Every call fails gracefully with {@link BillingClient.BillingResponseCode#BILLING_UNAVAILABLE}.
 */
public final class BillingResult {
    private final int responseCode;
    private final String debugMessage;

    private BillingResult(int responseCode, String debugMessage) {
        this.responseCode = responseCode;
        this.debugMessage = debugMessage;
    }

    public int getResponseCode() {
        return responseCode;
    }

    public String getDebugMessage() {
        return debugMessage;
    }

    public static Builder newBuilder() {
        return new Builder();
    }

    @Override
    public String toString() {
        return "BillingResult{responseCode=" + responseCode + ", debugMessage='" + debugMessage + "'}";
    }

    public static final class Builder {
        private int responseCode = BillingClient.BillingResponseCode.OK;
        private String debugMessage = "";

        public Builder setResponseCode(int responseCode) {
            this.responseCode = responseCode;
            return this;
        }

        public Builder setDebugMessage(String debugMessage) {
            this.debugMessage = debugMessage;
            return this;
        }

        public BillingResult build() {
            return new BillingResult(responseCode, debugMessage);
        }
    }
}
