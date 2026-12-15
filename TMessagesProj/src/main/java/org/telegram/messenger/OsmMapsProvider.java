package org.telegram.messenger;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.DashPathEffect;
import android.graphics.Point;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;

import androidx.core.content.ContextCompat;
import androidx.core.util.Consumer;

import org.osmdroid.api.IGeoPoint;
import org.osmdroid.api.IMapController;
import org.osmdroid.events.DelayedMapListener;
import org.osmdroid.events.MapListener;
import org.osmdroid.events.ScrollEvent;
import org.osmdroid.events.ZoomEvent;
import org.osmdroid.tileprovider.MapTileProviderBasic;
import org.osmdroid.tileprovider.tilesource.ITileSource;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.util.MapTileIndex;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;
import org.osmdroid.views.overlay.TilesOverlay;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.IMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.util.ArrayList;
import java.util.List;

import by.aprelteam.fossgram.maps.FossMapProviders;

/**
 * FOSS replacement for {@code GoogleMapsProvider}: renders maps with osmdroid
 * using OpenStreetMap based tile servers instead of Google Maps.
 */
public class OsmMapsProvider implements IMapsProvider {

    private static final ITileSource TILE_OSM = TileSourceFactory.MAPNIK;

    // Kept for the night style hook; the selected provider decides the tiles.
    private static final ITileSource TILE_DARK = TileSourceFactory.MAPNIK;

    private static final ITileSource TILE_SATELLITE = FossMapProviders.getSatelliteTileSource();

    @Override
    public void initializeMaps(Context context) {
        // osmdroid is configured in ApplicationLoader (user agent + cache paths)
    }

    @Override
    public IMapView onCreateMapView(Context context) {
        return new OsmMapView(context);
    }

    @Override
    public ICameraUpdate newCameraUpdateLatLng(LatLng latLng) {
        return new OsmCameraUpdate(latLng, null, null, 0);
    }

    @Override
    public ICameraUpdate newCameraUpdateLatLngZoom(LatLng latLng, float zoom) {
        return new OsmCameraUpdate(latLng, zoom, null, 0);
    }

    @Override
    public ICameraUpdate newCameraUpdateLatLngBounds(ILatLngBounds bounds, int padding) {
        return new OsmCameraUpdate(null, null, ((OsmLatLngBounds) bounds).bounds, padding);
    }

    @Override
    public ILatLngBoundsBuilder onCreateLatLngBoundsBuilder() {
        return new OsmLatLngBoundsBuilder();
    }

    @Override
    public IMapStyleOptions loadRawResourceStyle(Context context, int resId) {
        boolean dark = false;
        try {
            String name = context.getResources().getResourceEntryName(resId);
            dark = name != null && name.toLowerCase().contains("night");
        } catch (Throwable ignore) {
        }
        return new OsmMapStyleOptions(dark);
    }

    @Override
    public String getMapsAppPackageName() {
        return "org.osmdroid";
    }

    @Override
    public int getInstallMapsString() {
        return R.string.InstallGoogleMaps;
    }

    @Override
    public IMarkerOptions onCreateMarkerOptions() {
        return new OsmMarkerOptions();
    }

    @Override
    public ICircleOptions onCreateCircleOptions() {
        return new OsmCircleOptions();
    }

    private static GeoPoint toGeoPoint(LatLng latLng) {
        return new GeoPoint(latLng.latitude, latLng.longitude);
    }

    private static LatLng toLatLng(IGeoPoint geoPoint) {
        return new LatLng(geoPoint.getLatitude(), geoPoint.getLongitude());
    }

    public final static class OsmMapImpl implements IMap {
        private final MapView mapView;
        private final Context context;

        private int mapType = MAP_TYPE_NORMAL;
        private boolean darkStyle;
        private int paddingLeft, paddingTop, paddingRight, paddingBottom;

        private TilesOverlay labelsOverlay;

        private Consumer<Location> myLocationChangeListener;
        private MyLocationNewOverlay myLocationOverlay;

        private OnCameraMoveStartedListener cameraMoveStartedListener;
        private Runnable cameraMoveListener;
        private Runnable cameraIdleListener;
        private OnMarkerClickListener markerClickListener;

        private OsmMapImpl(MapView mapView) {
            this.mapView = mapView;
            this.context = mapView.getContext();
            mapView.setMultiTouchControls(true);
            mapView.setTilesScaledToDpi(true);
            mapView.getOverlayManager().getTilesOverlay().setLoadingBackgroundColor(0xff000000);
            applyTileSource();

            MapListener moveListener = new MapListener() {
                @Override
                public boolean onScroll(ScrollEvent event) {
                    onCameraMoved();
                    return false;
                }

                @Override
                public boolean onZoom(ZoomEvent event) {
                    onCameraMoved();
                    return false;
                }
            };
            mapView.addMapListener(moveListener);
            mapView.addMapListener(new DelayedMapListener(new MapListener() {
                @Override
                public boolean onScroll(ScrollEvent event) {
                    onCameraIdle();
                    return false;
                }

                @Override
                public boolean onZoom(ZoomEvent event) {
                    onCameraIdle();
                    return false;
                }
            }, 250));
        }

        private void onCameraMoved() {
            if (cameraMoveStartedListener != null) {
                cameraMoveStartedListener.onCameraMoveStarted(OnCameraMoveStartedListener.REASON_GESTURE);
            }
            if (cameraMoveListener != null) {
                cameraMoveListener.run();
            }
        }

        private void onCameraIdle() {
            if (cameraIdleListener != null) {
                cameraIdleListener.run();
            }
        }

        private void applyTileSource() {
            ITileSource source;
            if (mapType == MAP_TYPE_SATELLITE || mapType == MAP_TYPE_HYBRID) {
                source = TILE_SATELLITE;
            } else {
                source = FossMapProviders.getBaseTileSource(FossMapProviders.getSelected(), darkStyle);
            }
            mapView.setTileSource(source);
            updateLabelsOverlay(mapType == MAP_TYPE_HYBRID);
            mapView.invalidate();
        }

        /**
         * Real hybrid: satellite imagery plus a transparent labels/boundaries
         * overlay. Previously hybrid reused the satellite source, so it looked
         * identical to Satellite and had no place names at all.
         */
        private void updateLabelsOverlay(boolean enabled) {
            try {
                if (enabled) {
                    if (labelsOverlay == null) {
                        MapTileProviderBasic provider = new MapTileProviderBasic(
                                context, FossMapProviders.getHybridLabelsTileSource());
                        labelsOverlay = new TilesOverlay(provider, context);
                        labelsOverlay.setLoadingBackgroundColor(0x00000000);
                        labelsOverlay.setLoadingLineColor(0x00000000);
                        // Keep the labels below markers and the location overlay.
                        mapView.getOverlays().add(0, labelsOverlay);
                    }
                    labelsOverlay.setEnabled(true);
                } else if (labelsOverlay != null) {
                    labelsOverlay.setEnabled(false);
                }
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void setMapType(int mapType) {
            this.mapType = mapType;
            applyTileSource();
        }

        @Override
        public float getMaxZoomLevel() {
            return (float) mapView.getMaxZoomLevel();
        }

        @Override
        public float getMinZoomLevel() {
            return (float) mapView.getMinZoomLevel();
        }

        @Override
        public void setMyLocationEnabled(boolean enabled) {
            try {
                if (enabled) {
                    if (myLocationOverlay == null) {
                        myLocationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(context), mapView) {
                            @Override
                            public void onLocationChanged(Location location, IMyLocationProvider source) {
                                super.onLocationChanged(location, source);
                                if (myLocationChangeListener != null && location != null) {
                                    myLocationChangeListener.accept(location);
                                }
                            }
                        };
                        myLocationOverlay.enableMyLocation();
                        mapView.getOverlays().add(myLocationOverlay);
                    } else if (!myLocationOverlay.isMyLocationEnabled()) {
                        myLocationOverlay.enableMyLocation();
                    }
                } else if (myLocationOverlay != null) {
                    myLocationOverlay.disableMyLocation();
                }
                mapView.invalidate();
            } catch (Throwable ignore) {
            }
        }

        @Override
        public IUISettings getUiSettings() {
            return new OsmUISettings();
        }

        @Override
        public void setOnCameraMoveStartedListener(OnCameraMoveStartedListener listener) {
            cameraMoveStartedListener = listener;
        }

        @Override
        public void setOnCameraIdleListener(Runnable callback) {
            cameraIdleListener = callback;
        }

        @Override
        public CameraPosition getCameraPosition() {
            IGeoPoint center = mapView.getMapCenter();
            return new CameraPosition(toLatLng(center), (float) mapView.getZoomLevelDouble());
        }

        @Override
        public void setOnMapLoadedCallback(Runnable callback) {
            mapView.post(callback);
        }

        @Override
        public IProjection getProjection() {
            return new OsmProjection(mapView);
        }

        @Override
        public void setPadding(int left, int top, int right, int bottom) {
            paddingLeft = left;
            paddingTop = top;
            paddingRight = right;
            paddingBottom = bottom;
            // osmdroid doesn't support view padding, emulate it by offsetting the map center
            try {
                mapView.setMapCenterOffset((left - right) / 2, (top - bottom) / 2);
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void setMapStyle(IMapStyleOptions style) {
            darkStyle = style instanceof OsmMapStyleOptions && ((OsmMapStyleOptions) style).dark;
            applyTileSource();
        }

        @Override
        public IMarker addMarker(IMarkerOptions markerOptions) {
            OsmMarkerOptions options = (OsmMarkerOptions) markerOptions;
            Marker marker = new Marker(mapView);
            marker.setPosition(toGeoPoint(options.position));
            marker.setAnchor(options.anchorU, options.anchorV);
            marker.setTitle(options.title);
            marker.setSnippet(options.snippet);
            marker.setFlat(options.flat);
            marker.setRotation(options.rotation);
            marker.setInfoWindow(null);
            Drawable icon = null;
            if (options.iconBitmap != null) {
                icon = new BitmapDrawable(context.getResources(), options.iconBitmap);
            } else if (options.iconResId != 0) {
                icon = ContextCompat.getDrawable(context, options.iconResId);
            }
            if (icon != null) {
                marker.setIcon(icon);
            }
            OsmMarker osmMarker = new OsmMarker(marker, options);
            marker.setOnMarkerClickListener((m, mv) -> markerClickListener != null && markerClickListener.onClick(osmMarker));
            mapView.getOverlays().add(marker);
            mapView.invalidate();
            return osmMarker;
        }

        @Override
        public ICircle addCircle(ICircleOptions circleOptions) {
            OsmCircleOptions options = (OsmCircleOptions) circleOptions;
            Polygon polygon = new Polygon(mapView);
            polygon.setInfoWindow(null);
            polygon.setFillColor(options.fillColor);
            polygon.setStrokeColor(options.strokeColor);
            polygon.setStrokeWidth(Math.max(1, options.strokeWidth));
            if (options.dashed) {
                polygon.getOutlinePaint().setPathEffect(new DashPathEffect(new float[]{10, 10}, 0));
            }
            OsmCircle circle = new OsmCircle(polygon, options.center, options.radius);
            circle.update();
            mapView.getOverlays().add(polygon);
            mapView.invalidate();
            return circle;
        }

        @Override
        public void setOnMyLocationChangeListener(Consumer<Location> callback) {
            myLocationChangeListener = callback;
        }

        @Override
        public void setOnMarkerClickListener(OnMarkerClickListener markerClickListener) {
            this.markerClickListener = markerClickListener;
        }

        @Override
        public void setOnCameraMoveListener(Runnable callback) {
            cameraMoveListener = callback;
        }

        @Override
        public void animateCamera(ICameraUpdate update) {
            applyCamera((OsmCameraUpdate) update, true);
        }

        @Override
        public void animateCamera(ICameraUpdate update, ICancelableCallback callback) {
            applyCamera((OsmCameraUpdate) update, true);
            if (callback != null) {
                callback.onFinish();
            }
        }

        @Override
        public void animateCamera(ICameraUpdate update, int duration, ICancelableCallback callback) {
            applyCamera((OsmCameraUpdate) update, true);
            if (callback != null) {
                callback.onFinish();
            }
        }

        @Override
        public void moveCamera(ICameraUpdate update) {
            applyCamera((OsmCameraUpdate) update, false);
        }

        private void applyCamera(OsmCameraUpdate update, boolean animate) {
            IMapController controller = mapView.getController();
            if (update.bounds != null) {
                mapView.zoomToBoundingBox(update.bounds, animate, update.padding);
            } else if (update.latLng != null) {
                GeoPoint point = toGeoPoint(update.latLng);
                if (animate) {
                    controller.animateTo(point);
                } else {
                    controller.setCenter(point);
                }
                if (update.zoom != null) {
                    controller.setZoom(update.zoom);
                }
            }
            mapView.invalidate();
        }

        private final class OsmMarker implements IMarker {
            private final Marker marker;
            private final OsmMarkerOptions options;

            private OsmMarker(Marker marker, OsmMarkerOptions options) {
                this.marker = marker;
                this.options = options;
            }

            @Override
            public Object getTag() {
                return options.tag;
            }

            @Override
            public void setTag(Object tag) {
                options.tag = tag;
            }

            @Override
            public LatLng getPosition() {
                return toLatLng(marker.getPosition());
            }

            @Override
            public void setPosition(LatLng latLng) {
                options.position = latLng;
                marker.setPosition(toGeoPoint(latLng));
                mapView.invalidate();
            }

            @Override
            public void setRotation(float rotation) {
                options.rotation = (int) rotation;
                marker.setRotation(rotation);
                mapView.invalidate();
            }

            @Override
            public void setIcon(Bitmap bitmap) {
                marker.setIcon(new BitmapDrawable(context.getResources(), bitmap));
                mapView.invalidate();
            }

            @Override
            public void setIcon(int resId) {
                marker.setIcon(ContextCompat.getDrawable(context, resId));
                mapView.invalidate();
            }

            @Override
            public void remove() {
                mapView.getOverlays().remove(marker);
                mapView.invalidate();
            }
        }

        private final class OsmCircle implements ICircle {
            private final Polygon polygon;
            private LatLng center;
            private double radius;

            private OsmCircle(Polygon polygon, LatLng center, double radius) {
                this.polygon = polygon;
                this.center = center;
                this.radius = radius;
            }

            private void update() {
                polygon.setPoints(circlePoints(center, radius));
            }

            @Override
            public void setStrokeColor(int color) {
                polygon.setStrokeColor(color);
                mapView.invalidate();
            }

            @Override
            public void setFillColor(int color) {
                polygon.setFillColor(color);
                mapView.invalidate();
            }

            @Override
            public void setRadius(double radius) {
                this.radius = radius;
                update();
                mapView.invalidate();
            }

            @Override
            public double getRadius() {
                return radius;
            }

            @Override
            public void setCenter(LatLng latLng) {
                center = latLng;
                update();
                mapView.invalidate();
            }

            @Override
            public void remove() {
                mapView.getOverlays().remove(polygon);
                mapView.invalidate();
            }
        }
    }

    private static List<GeoPoint> circlePoints(LatLng center, double radius, int segments) {
        List<GeoPoint> points = new ArrayList<>(segments);
        double latRadius = radius / 111320.0;
        double lngRadius = radius / (111320.0 * Math.max(0.0001, Math.cos(Math.toRadians(center.latitude))));
        for (int i = 0; i < segments; i++) {
            double angle = 2 * Math.PI * i / segments;
            points.add(new GeoPoint(
                    center.latitude + latRadius * Math.sin(angle),
                    center.longitude + lngRadius * Math.cos(angle)
            ));
        }
        return points;
    }

    private static List<GeoPoint> circlePoints(LatLng center, double radius) {
        return circlePoints(center, radius, 64);
    }

    public final static class OsmProjection implements IProjection {
        private final MapView mapView;

        private OsmProjection(MapView mapView) {
            this.mapView = mapView;
        }

        @Override
        public Point toScreenLocation(LatLng latLng) {
            Point point = new Point();
            mapView.getProjection().toPixels(toGeoPoint(latLng), point);
            return point;
        }
    }

    public final static class OsmUISettings implements IUISettings {
        @Override
        public void setMyLocationButtonEnabled(boolean enabled) {
        }

        @Override
        public void setZoomControlsEnabled(boolean enabled) {
        }

        @Override
        public void setCompassEnabled(boolean enabled) {
        }
    }

    public final static class OsmCircleOptions implements ICircleOptions {
        private LatLng center = new LatLng(0, 0);
        private double radius;
        private int strokeColor = 0xff000000;
        private int fillColor = 0x00000000;
        private int strokeWidth = 2;
        private boolean dashed;

        @Override
        public ICircleOptions center(LatLng latLng) {
            center = latLng;
            return this;
        }

        @Override
        public ICircleOptions radius(double radius) {
            this.radius = radius;
            return this;
        }

        @Override
        public ICircleOptions strokeColor(int color) {
            strokeColor = color;
            return this;
        }

        @Override
        public ICircleOptions fillColor(int color) {
            fillColor = color;
            return this;
        }

        @Override
        public ICircleOptions strokePattern(List<PatternItem> patternItems) {
            dashed = patternItems != null && !patternItems.isEmpty();
            return this;
        }

        @Override
        public ICircleOptions strokeWidth(int width) {
            strokeWidth = width;
            return this;
        }
    }

    public final static class OsmMarkerOptions implements IMarkerOptions {
        private LatLng position = new LatLng(0, 0);
        private Bitmap iconBitmap;
        private int iconResId;
        private float anchorU = 0.5f, anchorV = 0.5f;
        private String title, snippet;
        private boolean flat;
        private int rotation;
        private Object tag;

        @Override
        public IMarkerOptions position(LatLng latLng) {
            position = latLng;
            return this;
        }

        @Override
        public IMarkerOptions icon(Bitmap bitmap) {
            iconBitmap = bitmap;
            iconResId = 0;
            return this;
        }

        @Override
        public IMarkerOptions icon(int resId) {
            iconResId = resId;
            iconBitmap = null;
            return this;
        }

        @Override
        public IMarkerOptions anchor(float lat, float lng) {
            anchorU = lat;
            anchorV = lng;
            return this;
        }

        @Override
        public IMarkerOptions title(String title) {
            this.title = title;
            return this;
        }

        @Override
        public IMarkerOptions snippet(String snippet) {
            this.snippet = snippet;
            return this;
        }

        @Override
        public IMarkerOptions flat(boolean flat) {
            this.flat = flat;
            return this;
        }
    }

    public final static class OsmLatLngBoundsBuilder implements ILatLngBoundsBuilder {
        private double north = -Double.MAX_VALUE, south = Double.MAX_VALUE;
        private double east = -Double.MAX_VALUE, west = Double.MAX_VALUE;

        @Override
        public ILatLngBoundsBuilder include(LatLng latLng) {
            north = Math.max(north, latLng.latitude);
            south = Math.min(south, latLng.latitude);
            east = Math.max(east, latLng.longitude);
            west = Math.min(west, latLng.longitude);
            return this;
        }

        @Override
        public ILatLngBounds build() {
            if (north < south) {
                north = south = 0;
                east = west = 0;
            }
            return new OsmLatLngBounds(new BoundingBox(north, east, south, west));
        }
    }

    public final static class OsmLatLngBounds implements ILatLngBounds {
        private final BoundingBox bounds;

        private OsmLatLngBounds(BoundingBox bounds) {
            this.bounds = bounds;
        }

        @Override
        public LatLng getCenter() {
            return new LatLng(
                    (bounds.getLatNorth() + bounds.getLatSouth()) / 2.0,
                    (bounds.getLonEast() + bounds.getLonWest()) / 2.0
            );
        }
    }

    public final static class OsmMapView implements IMapView {
        private final MapView mapView;

        private ITouchInterceptor dispatchInterceptor;
        private ITouchInterceptor interceptInterceptor;
        private Runnable onLayoutListener;

        private OsmMapView(Context context) {
            mapView = new MapView(context) {
                @Override
                public boolean dispatchTouchEvent(MotionEvent ev) {
                    if (dispatchInterceptor != null) {
                        return dispatchInterceptor.onInterceptTouchEvent(ev, super::dispatchTouchEvent);
                    }
                    return super.dispatchTouchEvent(ev);
                }

                @Override
                public boolean onInterceptTouchEvent(MotionEvent ev) {
                    if (interceptInterceptor != null) {
                        return interceptInterceptor.onInterceptTouchEvent(ev, super::onInterceptTouchEvent);
                    }
                    return super.onInterceptTouchEvent(ev);
                }

                @Override
                protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
                    super.onLayout(changed, left, top, right, bottom);
                    if (onLayoutListener != null) {
                        onLayoutListener.run();
                    }
                }
            };
            mapView.setTileSource(TILE_OSM);
            mapView.setMultiTouchControls(true);
            mapView.setTilesScaledToDpi(true);
            mapView.setMinZoomLevel(3d);
            mapView.setMaxZoomLevel(19d);
        }

        @Override
        public View getView() {
            return mapView;
        }

        @Override
        public void getMapAsync(Consumer<IMap> callback) {
            mapView.post(() -> callback.accept(new OsmMapImpl(mapView)));
        }

        @Override
        public void onResume() {
            mapView.onResume();
        }

        @Override
        public void onPause() {
            mapView.onPause();
        }

        @Override
        public void onCreate(Bundle savedInstance) {
        }

        @Override
        public void onDestroy() {
            try {
                mapView.onDetach();
            } catch (Throwable ignore) {
            }
        }

        @Override
        public void onLowMemory() {
        }

        @Override
        public void setOnDispatchTouchEventInterceptor(ITouchInterceptor touchInterceptor) {
            dispatchInterceptor = touchInterceptor;
        }

        @Override
        public void setOnInterceptTouchEventInterceptor(ITouchInterceptor touchInterceptor) {
            interceptInterceptor = touchInterceptor;
        }

        @Override
        public void setOnLayoutListener(Runnable callback) {
            onLayoutListener = callback;
        }
    }

    public final static class OsmCameraUpdate implements ICameraUpdate {
        private final LatLng latLng;
        private final Float zoom;
        private final BoundingBox bounds;
        private final int padding;

        private OsmCameraUpdate(LatLng latLng, Float zoom, BoundingBox bounds, int padding) {
            this.latLng = latLng;
            this.zoom = zoom;
            this.bounds = bounds;
            this.padding = padding;
        }
    }

    public final static class OsmMapStyleOptions implements IMapStyleOptions {
        private final boolean dark;

        private OsmMapStyleOptions(boolean dark) {
            this.dark = dark;
        }
    }
}
