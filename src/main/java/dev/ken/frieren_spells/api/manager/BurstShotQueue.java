// BurstShotQueue.java
package dev.ken.frieren_spells.api.manager;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

import java.util.*;

public final class BurstShotQueue {
    private BurstShotQueue() {}

    private static final List<Entry> ENTRIES = new ArrayList<>();

    public static void add(Entry e) {
        ENTRIES.add(e);
    }

    public static void tick(ServerLevel level) {
        for (int i = ENTRIES.size() - 1; i >= 0; i--) {
            Entry e = ENTRIES.get(i);
            if (e.level != level) continue;

            if (e.caster.isRemoved() || !e.caster.isAlive()) {
                ENTRIES.remove(i);
                continue;
            }

            e.delay--;
            if (e.delay <= 0) {
                e.fire.run();
                e.remaining--;

                if (e.remaining <= 0) {
                    ENTRIES.remove(i);
                } else {
                    e.delay = e.interval;
                }
            }
        }
    }

    public static final class Entry {
        public final ServerLevel level;
        public final LivingEntity caster;
        public int remaining;
        public int interval;
        public int delay;
        public final Runnable fire;

        public Entry(ServerLevel level, LivingEntity caster, int shots, int interval, Runnable fire) {
            this.level = level;
            this.caster = caster;
            this.remaining = shots;
            this.interval = interval;
            this.delay = 0;
            this.fire = fire;
        }
    }
}
