package org.transittr;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import org.json.JSONArray;
import org.json.JSONObject;

/** Historical station lift counts from the published IBB Metro Istanbul station feed. */
public final class StationAccessibility {
    private static final String SOURCE = "İBB Metro İstanbul istasyon kaydı · 04.11.2026";
    private static ArrayList<JourneyData.Station> stations;

    private StationAccessibility() {}

    private static synchronized ArrayList<JourneyData.Station> stations(Context context) {
        if (stations != null) return stations;
        ArrayList<JourneyData.Station> loaded = new ArrayList<JourneyData.Station>();
        InputStream in = null;
        try {
            in = context.getAssets().open("istanbul-station-access.json");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[2048];
            int n;
            while ((n = in.read(buffer)) != -1) {
                if (out.size() + n > 65536) return stations = loaded;
                out.write(buffer, 0, n);
            }
            JSONObject root = new JSONObject(new String(out.toByteArray(), "UTF-8"));
            if (root.optInt("schema", 0) != 1) return stations = loaded;
            JSONArray rows = root.optJSONArray("stations");
            if (rows == null || rows.length() > 300) return stations = loaded;
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.optJSONObject(i);
                if (row == null) continue;
                double lat = row.optDouble("lat", Double.NaN), lon = row.optDouble("lon", Double.NaN);
                int elevators = row.optInt("elevators", -1);
                String name = row.optString("name", "").trim();
                if (name.length() == 0 || elevators < 0 || elevators > 200
                        || lat < 35 || lat > 43 || lon < 25 || lon > 45) continue;
                JourneyData.Station station = new JourneyData.Station(name, lat, lon);
                station.elevatorCount = elevators;
                station.accessibilitySource = SOURCE;
                loaded.add(station);
            }
        } catch (Exception ignored) {
        } finally {
            if (in != null) try { in.close(); } catch (Exception ignored) {}
        }
        stations = loaded;
        return loaded;
    }

    public static void apply(Context context, JourneyData.Station station) {
        if (station == null) return;
        double nearest = 151;
        JourneyData.Station match = null;
        String normalized = CatalogStore.normalize(station.name);
        for (JourneyData.Station candidate : stations(context)) {
            double distance = JourneyPlanner.distance(station, candidate);
            if (distance > 150) continue;
            boolean sameName = normalized.equals(CatalogStore.normalize(candidate.name));
            if (sameName || distance < nearest) {
                nearest = distance;
                match = candidate;
                if (sameName && distance <= 150) break;
            }
        }
        if (match != null) {
            station.elevatorCount = match.elevatorCount;
            station.accessibilitySource = match.accessibilitySource;
        }
    }

    private static final class Counts {
        int listed, unlisted, unknown, busLegs;
    }

    private static Counts count(JourneyPlanner.Plan plan) {
        Counts result = new Counts();
        HashSet<String> seen = new HashSet<String>();
        if (plan == null) return result;
        for (JourneyPlanner.Leg leg : plan.legs) {
            if (!leg.rail) {
                result.busLegs++;
                continue;
            }
            for (JourneyData.Station stop : leg.stops) {
                String key = CatalogStore.normalize(stop.name) + "|" + Math.round(stop.lat * 10000) + "|" + Math.round(stop.lon * 10000);
                if (!seen.add(key)) continue;
                if (stop.elevatorCount < 0) result.unknown++;
                else if (stop.elevatorCount == 0) result.unlisted++;
                else result.listed++;
            }
        }
        return result;
    }

    /** Positive score means more rail stops have a recorded lift; unknown is never treated as accessible. */
    public static int preferenceScore(JourneyPlanner.Plan plan) {
        Counts c = count(plan);
        return c.listed * 100 - c.unlisted * 100 - c.unknown;
    }

    public static String summary(JourneyPlanner.Plan plan) {
        Counts c = count(plan);
        if (c.listed + c.unlisted + c.unknown == 0)
            return "Erişilebilirlik: bu rota için doğrulanmış istasyon asansör verisi yok.";
        StringBuilder text = new StringBuilder("İBB istasyon kaydı: ").append(c.listed)
                .append(" durakta asansör listeli, ").append(c.unlisted)
                .append(" durakta asansör listelenmemiş, ").append(c.unknown)
                .append(" durakta bilgi yok. Kayıt 04.11.2026 tarihli.");
        if (c.busLegs > 0) text.append(" Otobüs duraklarının rampası ve aracın erişilebilirliği bu rota için doğrulanmadı.");
        text.append(" Asansörün çalışması, giriş/çıkış bağlantısı ve yaya yolunun erişilebilirliği canlı doğrulanmıyor.");
        return text.toString();
    }
}
