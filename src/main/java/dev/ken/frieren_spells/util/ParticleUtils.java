package dev.ken.frieren_spells.util;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class ParticleUtils {

    private ParticleUtils() {}

    /** 全プレイヤーに longDistance=true で送信 */
    public static void sendToAll(ServerLevel sl,
                                 ParticleOptions type,
                                 Vec3 pos,
                                 int count,
                                 double dx, double dy, double dz,
                                 double speed) {

        for (ServerPlayer sp : sl.players()) {
            sl.sendParticles(
                    sp,
                    type,
                    true,              // ★ longDistance
                    pos.x, pos.y, pos.z,
                    count,
                    dx, dy, dz,
                    speed
            );
        }
    }
}
