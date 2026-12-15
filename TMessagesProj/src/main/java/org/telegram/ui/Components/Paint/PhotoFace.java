package org.telegram.ui.Components.Paint;

import android.graphics.PointF;

/**
 * Face data placeholder. The FOSS build does not ship Google Play Services face detection,
 * so no faces are ever detected and masks use the default placement.
 */
public class PhotoFace {
    public boolean isSufficient() {
        return false;
    }

    public PointF getPointForAnchor(int anchor) {
        return null;
    }

    public float getWidthForAnchor(int anchor) {
        return 0;
    }

    public float getAngle() {
        return 0;
    }
}
