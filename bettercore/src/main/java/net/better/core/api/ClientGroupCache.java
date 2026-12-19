package net.better.core.api;

import java.util.ArrayList;
import java.util.List;

/** Client side view of the group list, refreshed by the network sync packet. */
public final class ClientGroupCache {
    private static List<Group> cache = new ArrayList<>();

    private ClientGroupCache() {
    }

    public static synchronized void apply(String json) {
        cache = GroupService.parse(json);
    }

    public static synchronized List<Group> all() {
        if (cache.isEmpty()) {
            cache = new ArrayList<>(GroupRegistry.all());
        }
        return cache;
    }

    public static synchronized void invalidate() {
        cache = new ArrayList<>();
    }
}
