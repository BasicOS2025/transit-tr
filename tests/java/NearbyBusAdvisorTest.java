package org.transittr;

import java.util.ArrayList;

public final class NearbyBusAdvisorTest {
    public static void main(String[] args) {
        JourneyPlanner.Network network = new JourneyPlanner.Network();
        JourneyData.Station station = new JourneyData.Station("Merkez", 41.0000, 29.0000);
        network.stop(1, "Metro yanı", "101", 41.0005, 29.0000);
        network.stop(2, "Uzak", "102", 41.0200, 29.0000);
        network.stop(3, "Geçersiz", "103", Double.NaN, Double.NaN);
        network.line("12A", "Ring", false, new int[]{1, 2});
        network.line("R1", "Raylı", true, new int[]{1, 2});
        network.line("99", "Uzak hat", false, new int[]{2, 3});

        ArrayList<NearbyBusAdvisor.Option> options = NearbyBusAdvisor.find(network, station, 350, 5);
        if (options.size() != 1) throw new AssertionError("expected only nearby bus option: " + options.size());
        if (!"12A".equals(options.get(0).lineCode) || !"101".equals(options.get(0).stop.code))
            throw new AssertionError("wrong route or boarding stop");
        if (NearbyBusAdvisor.find(network, station, 0, 5).size() != 0)
            throw new AssertionError("invalid radius must return no suggestions");
        if (NearbyBusAdvisor.find(network, new JourneyData.Station("invalid", 0, 0), 350, 5).size() != 0)
            throw new AssertionError("invalid rail station must return no suggestions");
        System.out.println("Nearby bus route suggestions passed");
    }
}
