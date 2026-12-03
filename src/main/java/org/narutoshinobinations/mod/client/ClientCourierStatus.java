package org.narutoshinobinations.mod.client;

import java.util.List;
import java.util.UUID;
import org.narutoshinobinations.mod.CourierPackets;

/** The last courier list the server sent for the open storage screen. */
public final class ClientCourierStatus {
    private static List<CourierPackets.Entry> couriers = List.of();
    private static UUID chosen;

    private ClientCourierStatus() {
    }

    public static void set(List<CourierPackets.Entry> list, UUID pick) {
        couriers = List.copyOf(list);
        chosen = pick;
    }

    public static List<CourierPackets.Entry> couriers() { return couriers; }
    public static UUID chosen() { return chosen; }
}
