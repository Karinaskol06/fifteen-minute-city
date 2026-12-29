package com.fifteenminutecity.adapter.out.routing.openrouteservice;

import java.util.List;

/** Matrix: a box for 2 forms we send and get back */
final class MatrixJson {

    // What we send
    record Request(
            // Point 0 is an address, found places come after it
            List<List<Double>> locations, List<String> sources,
            // Go to points and tell time and meters (metrics)
            List<String> destinations, List<String> metrics) {}

    // What we get from openrouteservice (measured metrics)
    record Response(List<List<Double>> durations, List<List<Double>> distances) {

        // If 2 places were sent, should be 2 durations and 2 distances
        boolean hasOneRowOf(int places) {
            return isOneRowOf(places, durations) && isOneRowOf(places, distances);
        }

        private static boolean isOneRowOf(int places, List<List<Double>> table) {
            return table != null
                    && table.size() == 1
                    && table.getFirst() != null
                    && table.getFirst().size() == places;
        }
    }

    private MatrixJson() {}
}
