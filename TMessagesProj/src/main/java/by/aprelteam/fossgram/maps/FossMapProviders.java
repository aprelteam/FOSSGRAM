/*

 This is the source code of FOSSGRAM for Android.

 FOSS raster map providers. Telegram's stock map layer is rendered by
 osmdroid, so the selector can only offer raster XYZ tile servers: vector
 styles (OpenFreeMap / MapLibre) need a different renderer and are not
 listed here. Every provider below is keyless and does not use Google.
 Satellite imagery uses Esri World Imagery; Hybrid adds transparent Esri
 reference labels on top of the satellite layer.

*/

package by.aprelteam.fossgram.maps;

import android.content.SharedPreferences;

import org.osmdroid.tileprovider.tilesource.ITileSource;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.MapTileIndex;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;

public final class FossMapProviders {

    public static final int OSM_STANDARD = 0;
    public static final int OSM_GERMANY = 1;
    public static final int OPEN_TOPO = 2;
    public static final int OSM_HOT = 3;
    public static final int CYCLOSM = 4;
    public static final int OSM_FRANCE = 5;

    private static final int PROVIDER_COUNT = 6;
    private static final String PREF_KEY = "fossgram_map_provider";

    private FossMapProviders() {}

    public static int getSelected() {
        SharedPreferences preferences = MessagesController.getGlobalMainSettings();
        if (preferences == null) {
            return OSM_STANDARD;
        }
        int value = preferences.getInt(PREF_KEY, OSM_STANDARD);
        return value >= 0 && value < PROVIDER_COUNT ? value : OSM_STANDARD;
    }

    public static void setSelected(int provider) {
        SharedPreferences preferences = MessagesController.getGlobalMainSettings();
        if (preferences != null) {
            preferences.edit().putInt(PREF_KEY, clamp(provider)).apply();
        }
    }

    public static int clamp(int provider) {
        return provider >= 0 && provider < PROVIDER_COUNT ? provider : OSM_STANDARD;
    }

    public static CharSequence[] getNames() {
        return new CharSequence[] {
                LocaleController.getString(R.string.MapProviderOsm),
                LocaleController.getString(R.string.MapProviderOsmDe),
                LocaleController.getString(R.string.MapProviderOpenTopo),
                LocaleController.getString(R.string.MapProviderHot),
                LocaleController.getString(R.string.MapProviderCyclOsm),
                LocaleController.getString(R.string.MapProviderOsmFr),
        };
    }

    public static String getCopyright(int provider) {
        switch (provider) {
            case OSM_GERMANY:
                return "? OpenStreetMap contributors";
            case OPEN_TOPO:
                return "? OpenTopoMap (CC-BY-SA), ? OpenStreetMap contributors";
            case OSM_HOT:
                return "? OpenStreetMap contributors, HOT";
            case CYCLOSM:
                return "? CyclOSM, ? OpenStreetMap contributors";
            case OSM_FRANCE:
                return "? OpenStreetMap France, ? OpenStreetMap contributors";
            case OSM_STANDARD:
            default:
                return "? OpenStreetMap contributors";
        }
    }

    /** Base map for MAP_TYPE_NORMAL. */
    public static ITileSource getBaseTileSource(int provider, boolean darkStyle) {
        switch (clamp(provider)) {
            case OSM_GERMANY:
                return new XYTileSource(
                        "OSMDE", 0, 18, 256, ".png",
                        new String[] {
                                "https://tile.openstreetmap.de/",
                        },
                        getCopyright(OSM_GERMANY));
            case OPEN_TOPO:
                return new XYTileSource(
                        "OpenTopoMap", 0, 17, 256, ".png",
                        new String[] {
                                "https://a.tile.opentopomap.org/",
                                "https://b.tile.opentopomap.org/",
                                "https://c.tile.opentopomap.org/",
                        },
                        getCopyright(OPEN_TOPO));
            case OSM_HOT:
                return new XYTileSource(
                        "OSMHot", 0, 20, 256, ".png",
                        new String[] {
                                "https://a.tile.openstreetmap.fr/hot/",
                                "https://b.tile.openstreetmap.fr/hot/",
                                "https://c.tile.openstreetmap.fr/hot/",
                        },
                        getCopyright(OSM_HOT));
            case CYCLOSM:
                return new XYTileSource(
                        "CyclOSM", 0, 20, 256, ".png",
                        new String[] {
                                "https://a.tile-cyclosm.openstreetmap.fr/cyclosm/",
                                "https://b.tile-cyclosm.openstreetmap.fr/cyclosm/",
                                "https://c.tile-cyclosm.openstreetmap.fr/cyclosm/",
                        },
                        getCopyright(CYCLOSM));
            case OSM_FRANCE:
                return new XYTileSource(
                        "OSMFrance", 0, 20, 256, ".png",
                        new String[] {
                                "https://a.tile.openstreetmap.fr/osmfr/",
                                "https://b.tile.openstreetmap.fr/osmfr/",
                                "https://c.tile.openstreetmap.fr/osmfr/",
                        },
                        getCopyright(OSM_FRANCE));
            case OSM_STANDARD:
            default:
                return TileSourceFactory.MAPNIK;
        }
    }

    public static String getStaticTileUrl(int zoom, int x, int y) {
        switch (getSelected()) {
            case OSM_GERMANY:
                return "https://tile.openstreetmap.de/" + zoom + "/" + x + "/" + y + ".png";
            case OPEN_TOPO:
                return "https://a.tile.opentopomap.org/" + zoom + "/" + x + "/" + y + ".png";
            case OSM_HOT:
                return "https://a.tile.openstreetmap.fr/hot/" + zoom + "/" + x + "/" + y + ".png";
            case CYCLOSM:
                return "https://a.tile-cyclosm.openstreetmap.fr/cyclosm/" + zoom + "/" + x + "/" + y + ".png";
            case OSM_FRANCE:
                return "https://a.tile.openstreetmap.fr/osmfr/" + zoom + "/" + x + "/" + y + ".png";
            case OSM_STANDARD:
            default:
                return "https://tile.openstreetmap.org/" + zoom + "/" + x + "/" + y + ".png";
        }
    }

    public static ITileSource getSatelliteTileSource() {
        return EsriWorldImagery.INSTANCE;
    }

    /** Transparent labels/boundaries layer drawn on top of satellite imagery. */
    public static ITileSource getHybridLabelsTileSource() {
        return EsriReferenceLabels.INSTANCE;
    }

    private static final class EsriWorldImagery extends OnlineTileSourceBase {
        private static final EsriWorldImagery INSTANCE = new EsriWorldImagery();

        private EsriWorldImagery() {
            super("EsriWorldImagery", 0, 19, 256, "",
                    new String[]{"https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"},
                    "? Esri, Maxar, Earthstar Geographics");
        }

        @Override
        public String getTileURLString(long pMapTileIndex) {
            return getBaseUrl()
                    + MapTileIndex.getZoom(pMapTileIndex) + "/"
                    + MapTileIndex.getY(pMapTileIndex) + "/"
                    + MapTileIndex.getX(pMapTileIndex);
        }
    }

    private static final class EsriReferenceLabels extends OnlineTileSourceBase {
        private static final EsriReferenceLabels INSTANCE = new EsriReferenceLabels();

        private EsriReferenceLabels() {
            super("EsriReferenceLabels", 0, 19, 256, "",
                    new String[]{"https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/"},
                    "? Esri");
        }

        @Override
        public String getTileURLString(long pMapTileIndex) {
            return getBaseUrl()
                    + MapTileIndex.getZoom(pMapTileIndex) + "/"
                    + MapTileIndex.getY(pMapTileIndex) + "/"
                    + MapTileIndex.getX(pMapTileIndex);
        }
    }
}
