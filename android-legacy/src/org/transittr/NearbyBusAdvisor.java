package org.transittr;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;

/** Finds catalogued bus stops near a rail station; it never invents a live arrival time. */
public final class NearbyBusAdvisor {
    public static final class Option {
        public final String lineCode;
        public final String lineName;
        public final boolean ring;
        public final JourneyData.Station stop;
        public final double distanceMeters;

        Option(String code, String name, JourneyData.Station station, double distance) {
            lineCode = code;
            lineName = name;
            String searchable = (code + " " + name).toLowerCase(java.util.Locale.US);
            ring = searchable.contains("ring");
            stop = station;
            distanceMeters = distance;
        }

        public String label() {
            return (ring ? "Ring · " : "") + lineCode + " · " + stop.name + " · " + Math.round(distanceMeters) + " m";
        }
    }

    private NearbyBusAdvisor() {}

    public static ArrayList<Option> find(JourneyPlanner.Network network,
            JourneyData.Station station, double radiusMeters, int limit) {
        ArrayList<Option> result = new ArrayList<Option>();
        if (network == null || !JourneyPlanner.valid(station)
                || Double.isNaN(radiusMeters) || Double.isInfinite(radiusMeters)
                || radiusMeters < 1 || radiusMeters > 2000 || limit < 1 || limit > 20) return result;
        HashSet<String> seen = new HashSet<String>();
        for (JourneyPlanner.Line line : network.lines) {
            if (line.rail || line.ids.length < 2) continue;
            JourneyData.Station nearest = null;
            double best = Double.POSITIVE_INFINITY;
            for (int id : line.ids) {
                JourneyData.Station stop = network.stops.get(Integer.valueOf(id));
                if (!JourneyPlanner.valid(stop)) continue;
                double distance = JourneyPlanner.distance(station, stop);
                if (distance < best) { best = distance; nearest = stop; }
            }
            if (nearest == null || best > radiusMeters) continue;
            String key = line.code.toLowerCase(java.util.Locale.US) + "|" + nearest.code;
            if (seen.add(key)) result.add(new Option(line.code, line.name, nearest, best));
        }
        Collections.sort(result, new Comparator<Option>() {
            public int compare(Option a, Option b) {
                if (a.ring != b.ring) return a.ring ? -1 : 1;
                return Double.compare(a.distanceMeters, b.distanceMeters);
            }
        });
        while (result.size() > limit) result.remove(result.size() - 1);
        return result;
    }
}
