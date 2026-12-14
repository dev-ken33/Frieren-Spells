package dev.ken.frieren_spells.network.msg.job;

import dev.ken.frieren_spells.api.caps.status.InnateSkillType;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.util.AdvancementUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;     // ★ResourceLocationをインポート
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ChooseJobC2S(int jobId) {
    public static void encode(ChooseJobC2S msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.jobId());
    }

    public static ChooseJobC2S decode(FriendlyByteBuf buf) {
        return new ChooseJobC2S(buf.readVarInt());
    }

    public static void handle(ChooseJobC2S msg, Supplier<NetworkEvent.Context> ctx) {
        var c = ctx.get();
        ServerPlayer sp = c.getSender();
        if (sp == null) {
            c.setPacketHandled(true);
            return;
        }

        c.enqueueWork(() -> sp.getCapability(StatusProvider.CAP).ifPresent(statusData -> {
            if (statusData.getJobClass() != JobType.NONE) return;

            JobType chosen = JobType.fromId(msg.jobId());
            RaceType race = statusData.getRace();

            // 1. 種族と職業の適正チェック
            boolean isValid = isIsValid(race, chosen);

            if (!isValid) chosen = JobType.NONE;
            statusData.setJobClass(chosen);

            // 2. 天賦スキルの抽選（人間のみ、40%の確率）
            if (race == RaceType.HUMAN && Math.random() < 0.4) {
                switch (chosen) {
                    case MAGE -> statusData.setInnateSkill(InnateSkillType.QUICK_DRAW);
                    case WARRIOR -> statusData.setInnateSkill(InnateSkillType.TOUGH);
                    case PRIEST -> statusData.setInnateSkill(InnateSkillType.GODDESS_BLESSING);
                    case HERO -> statusData.setInnateSkill(InnateSkillType.FUTURE_SIGHT);
                    default -> statusData.setInnateSkill(InnateSkillType.NONE);
                }
            } else {
                statusData.setInnateSkill(InnateSkillType.NONE);
            }

            // 3. ステータスを再計算
            statusData.recalculateStats(sp);

            // 4. 計算された正しい最大値で、現在のマナとスタミナを全回復させる
            statusData.setMana(statusData.getEffectiveStatus().getMaxMana());
            statusData.setStamina(statusData.getEffectiveStatus().getMaxStamina());

            // 5. 全データを同期
            statusData.syncAll(sp);

            // ==========================================
            // 6. ★ 職業決定の実績を付与する処理を追加！
            // ==========================================
            if (chosen != JobType.NONE) {
                ResourceLocation jobAdvancement = switch (chosen) {
                    case MAGE -> new ResourceLocation("frieren_spells", "mage/mage_root");
                    case WARRIOR -> new ResourceLocation("frieren_spells", "warrior/warrior_root");
                    case PRIEST -> new ResourceLocation("frieren_spells", "priest/priest_root");
                    case HERO -> new ResourceLocation("frieren_spells", "hero/hero_root");
                    default -> null;
                };

                // IDが正しく設定されていれば実績を付与
                if (jobAdvancement != null) {
                    AdvancementUtil.grantAdvancement(sp, jobAdvancement);
                }
            }

        }));
        c.setPacketHandled(true);
    }

    private static boolean isIsValid(RaceType race, JobType chosen) {
        boolean isValid = false;
        if (race == RaceType.HUMAN) {
            isValid = true;
        } else if (race == RaceType.ELF && chosen == JobType.MAGE) {
            isValid = true;
        } else if (race == RaceType.DWARF && chosen == JobType.WARRIOR) {
            isValid = true;
        } else if (race == RaceType.DEMON && (chosen == JobType.MAGE || chosen == JobType.WARRIOR)) {
            isValid = true;
        } else if (chosen == JobType.NONE) {
            isValid = true;
        }
        return isValid;
    }
}