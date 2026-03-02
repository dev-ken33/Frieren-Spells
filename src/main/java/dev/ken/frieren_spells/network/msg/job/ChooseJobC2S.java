package dev.ken.frieren_spells.network.msg.job;

import dev.ken.frieren_spells.api.caps.status.InnateSkillType;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.caps.status.RaceType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import net.minecraft.network.FriendlyByteBuf;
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
            boolean isValid = false;
            if (race == RaceType.HUMAN) {
                isValid = true; // 人間は全職業OK
            } else if (race == RaceType.ELF && chosen == JobType.MAGE) {
                isValid = true;
            } else if (race == RaceType.DWARF && chosen == JobType.WARRIOR) {
                isValid = true;
            } else if (race == RaceType.DEMON && (chosen == JobType.MAGE || chosen == JobType.WARRIOR)) {
                isValid = true;
            } else if (chosen == JobType.NONE) {
                isValid = true;
            }

            if (!isValid) chosen = JobType.NONE;
            statusData.setJobClass(chosen);

            // 2. 人間専用：職業による「魔力」と「スタミナ」の初期化
            if (race == RaceType.HUMAN) {
                if (chosen == JobType.MAGE || chosen == JobType.PRIEST) {
                    // 魔法系職業：魔力100、スタミナ0
                    statusData.setMaxMana(100.0f);
                    statusData.setMana(100.0f);
                    statusData.setMaxStamina(0.0f);
                    statusData.setStamina(0.0f);
                }
                else if (chosen == JobType.WARRIOR || chosen == JobType.HERO) {
                    // 物理系職業：スタミナ100、魔力0
                    statusData.setMaxStamina(100.0f);
                    statusData.setStamina(100.0f);
                    statusData.setMaxMana(0.0f);
                    statusData.setMana(0.0f);
                }
            } else {
                // 人間以外（ドワーフの戦士など）が選んだ場合も、スタミナを100にしておく
                if (chosen == JobType.WARRIOR || chosen == JobType.HERO) {
                    statusData.setMaxStamina(100.0f);
                    statusData.setStamina(100.0f);
                }
            }

            // 3. 天賦スキルの抽選（人間のみ、40%の確率）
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

            // 全データを同期
            statusData.syncAll(sp);
        }));
        c.setPacketHandled(true);
    }
}