package dev.ken.frieren_spells.api.mana_manipulation;

import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.mana_manipulation.*;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryBuilder;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;


public class ManipulationRegistry {
    public static final ResourceKey<Registry<AbstractManaManipulation>> KEY =
            ResourceKey.createRegistryKey(Main.id("mana_manipulations"));

    public static final DeferredRegister<AbstractManaManipulation> MANIPULATIONS =
            DeferredRegister.create(KEY, Main.MODID);

    // ★ この部分が足りていなかったはずです！
    public static final Supplier<IForgeRegistry<AbstractManaManipulation>> REGISTRY =
            MANIPULATIONS.makeRegistry(() -> new RegistryBuilder<AbstractManaManipulation>()
                    .setName(Main.id("mana_manipulations"))
            );

    public static AbstractManaManipulation get(ResourceLocation id) {
        return REGISTRY.get().getValue(id);
    }

    // == 魔力操作の登録リスト ==

    /** 魔力探知: 周囲の魔力源を見つける */
    public static final RegistryObject<AbstractManaManipulation> MANA_DETECTION =
            MANIPULATIONS.register("detection", ManaDetection::new);

    /** 魔力制限: 外に漏れる魔力を抑え、弱く見せかける */
    public static final RegistryObject<AbstractManaManipulation> RESTRICTION =
            MANIPULATIONS.register("restriction", ManaRestriction::new);

    /** 魔力隠蔽: 魔力を完全に断ち、探知から逃れる */
    public static final RegistryObject<AbstractManaManipulation> CONCEALMENT =
            MANIPULATIONS.register("concealment", ManaConcealment::new);

    /** 魔力の壁: 物理・魔法ダメージを軽減するバリア（今回追加） */
    public static final RegistryObject<AbstractManaManipulation> MANA_SHIELD =
            MANIPULATIONS.register("mana_shield", ManaShield::new);

    /** 身体強化: 移動速度や攻撃力を底上げする（今回追加） */
    public static final RegistryObject<AbstractManaManipulation> MANA_REINFORCEMENT =
            MANIPULATIONS.register("mana_reinforcement", ManaReinforcement::new);

    /** 逆探知: 自分を探知している存在を特定する
    public static final RegistryObject<AbstractManaManipulation> REVERSE_DETECTION =
            MANIPULATIONS.register("reverse_detection", () -> new ReverseDetection());  */

    public static void register(IEventBus bus) {
        MANIPULATIONS.register(bus);
    }
}
