package dev.groundstation.ingest;

import java.util.HashMap;
import java.util.Map;

/**
 * Accepts a packet only if its 14-bit CCSDS sequence count is newer than the last one seen for its APID.
 * shortcut: one guard per connection, so the window resets on reconnect (the firmware's counters also reset
 * when Renode restarts); persist last-seen counts per APID if replays across passes matter.
 */
public class ReplayGuard {

    private static final int MOD = 1 << 14;
    private static final int HALF = MOD / 2;

    private final Map<Integer, Integer> lastSeen = new HashMap<>();

    public boolean accept(int apid, int seq) {
        Integer last = lastSeen.get(apid);
        if (last != null) {
            int ahead = Math.floorMod(seq - last, MOD);
            if (ahead == 0 || ahead >= HALF) return false;
        }
        lastSeen.put(apid, seq);
        return true;
    }
}
