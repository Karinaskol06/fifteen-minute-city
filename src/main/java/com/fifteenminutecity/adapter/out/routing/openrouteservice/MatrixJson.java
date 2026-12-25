package com.fifteenminutecity.adapter.out.routing.openrouteservice;

import java.util.List;

/** Matrix: a table of times and distances between points. */
final class MatrixJson {

    /** Sources and destinations are positions in the list of locations. */
    record Request(
            List<List<Double>> locations, List<String> sources, List<String> destinations, List<String> metrics) {}

    /** One row per source, one number per destination: seconds and metres. Null means no way there. */
    record Response(List<List<Double>> durations, List<List<Double>> distances) {

        /** With a missing number, every place after it would get the time of its neighbour. */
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
