package org.telegram.messenger;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;

import androidx.core.util.Consumer;

import java.util.HashMap;

/**
 * FOSS replacement for the Google Play Services fused location provider.
 * Uses the plain Android {@link LocationManager} (GPS / network / passive providers).
 */
public class AndroidLocationProvider implements ILocationServiceProvider {

    private Context context;
    private LocationManager locationManager;

    private final HashMap<ILocationListener, LocationListener> listeners = new HashMap<>();

    @Override
    public void init(Context context) {
        this.context = context.getApplicationContext();
        locationManager = (LocationManager) this.context.getSystemService(Context.LOCATION_SERVICE);
    }

    @Override
    public ILocationRequest onCreateLocationRequest() {
        return new AndroidLocationRequest();
    }

    @Override
    public IMapApiClient onCreateLocationServicesAPI(Context context, IAPIConnectionCallbacks connectionCallbacks, IAPIOnConnectionFailedListener failedListener) {
        return new AndroidMapApiClient(connectionCallbacks, failedListener);
    }

    @Override
    public boolean checkServices() {
        if (locationManager == null) {
            return false;
        }
        try {
            return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        } catch (Throwable e) {
            return false;
        }
    }

    @SuppressLint("MissingPermission")
    @Override
    public void getLastLocation(Consumer<Location> callback) {
        Location best = null;
        if (locationManager != null) {
            for (String provider : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER}) {
                try {
                    Location location = locationManager.getLastKnownLocation(provider);
                    if (location != null && (best == null || location.getTime() > best.getTime())) {
                        best = location;
                    }
                } catch (Throwable ignore) {
                }
            }
        }
        final Location result = best;
        AndroidUtilities.runOnUIThread(() -> callback.accept(result));
    }

    @SuppressLint("MissingPermission")
    @Override
    public void requestLocationUpdates(ILocationRequest request, ILocationListener locationListener) {
        if (locationManager == null || locationListener == null) {
            return;
        }
        long minTime = 1000;
        if (request instanceof AndroidLocationRequest) {
            minTime = Math.max(0, ((AndroidLocationRequest) request).interval);
        }
        LocationListener listener = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                locationListener.onLocationChanged(location);
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }

            @Override
            public void onProviderEnabled(String provider) {
            }

            @Override
            public void onProviderDisabled(String provider) {
            }
        };
        listeners.put(locationListener, listener);
        boolean requested = false;
        for (String provider : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
            try {
                locationManager.requestLocationUpdates(provider, minTime, 0, listener, Looper.getMainLooper());
                requested = true;
            } catch (Throwable ignore) {
            }
        }
        if (!requested) {
            try {
                locationManager.requestLocationUpdates(LocationManager.PASSIVE_PROVIDER, minTime, 0, listener, Looper.getMainLooper());
            } catch (Throwable ignore) {
            }
        }
    }

    @Override
    public void removeLocationUpdates(ILocationListener locationListener) {
        if (locationManager == null || locationListener == null) {
            return;
        }
        LocationListener listener = listeners.remove(locationListener);
        if (listener != null) {
            try {
                locationManager.removeUpdates(listener);
            } catch (Throwable ignore) {
            }
        }
    }

    @Override
    public void checkLocationSettings(ILocationRequest request, Consumer<Integer> callback) {
        final int status = checkServices() ? STATUS_SUCCESS : STATUS_RESOLUTION_REQUIRED;
        AndroidUtilities.runOnUIThread(() -> callback.accept(status));
    }

    private static class AndroidLocationRequest implements ILocationRequest {
        private int priority = PRIORITY_BALANCED_POWER_ACCURACY;
        private long interval = 1000;
        private long fastestInterval = 1000;

        @Override
        public void setPriority(int priority) {
            this.priority = priority;
        }

        @Override
        public void setInterval(long interval) {
            this.interval = interval;
        }

        @Override
        public void setFastestInterval(long interval) {
            this.fastestInterval = interval;
        }
    }

    private static class AndroidMapApiClient implements IMapApiClient {
        private final IAPIConnectionCallbacks connectionCallbacks;
        private boolean connected;

        private AndroidMapApiClient(IAPIConnectionCallbacks connectionCallbacks, IAPIOnConnectionFailedListener failedListener) {
            this.connectionCallbacks = connectionCallbacks;
        }

        @Override
        public void connect() {
            if (connected) {
                return;
            }
            connected = true;
            AndroidUtilities.runOnUIThread(() -> {
                if (connected && connectionCallbacks != null) {
                    connectionCallbacks.onConnected(null);
                }
            });
        }

        @Override
        public void disconnect() {
            if (!connected) {
                return;
            }
            connected = false;
            if (connectionCallbacks != null) {
                connectionCallbacks.onConnectionSuspended(0);
            }
        }
    }
}
