package dev.ken.frieren_spells.api.manager;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CooldownTracker {
    private final Map<UUID, Map<ResourceLocation, Integer>> map = new HashMap<>();

    public void tick(ServerPlayer player) {
        Map<ResourceLocation, Integer> cds = map.get(player.getUUID());
        if (cds == null) return;

        cds.entrySet().removeIf(e -> {
            int v = e.getValue() - 1;
            if (v <= 0) return true;
            e.setValue(v);
            return false;
        });
    }
    

    public boolean isOnCooldown(ServerPlayer player, ResourceLocation spellId) {
        Map<ResourceLocation, Integer> cds = map.get(player.getUUID());
        if (cds == null) return false;
        return cds.getOrDefault(spellId, 0) > 0;
    }

    public void setCooldown(ServerPlayer player, ResourceLocation spellId, int ticks) {
        map.computeIfAbsent(player.getUUID(), k -> new HashMap<>()).put(spellId, ticks);
    }
}
