package org.telegram.messenger;

import org.telegram.tgnet.ConnectionsManager;

/**
 * FOSS stub: reCAPTCHA requires Google Play Services and is not available here.
 * The server is told about the failure with the usual RECAPTCHA_FAILED_* token.
 */
public class CaptchaController {
    public static void request(int currentAccount, int requestToken, int generation, String action, String key_id) {
        FileLog.d("CaptchaController: reCAPTCHA is not available in the FOSS build");
        AndroidUtilities.runOnUIThread(() ->
            ConnectionsManager.native_receivedCaptchaResult(currentAccount, requestToken, generation, "RECAPTCHA_FAILED_UNSUPPORTED"));
    }
}
