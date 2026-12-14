package dev.ken.frieren_spells.api.spell;

import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.spell.attack.*;
import dev.ken.frieren_spells.spell.folk.FlowerFieldSpell;
import dev.ken.frieren_spells.spell.support.*;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

import java.util.function.Supplier;

public class SpellRegistry {

    // ★ AbstractAttackSpell から AbstractSpell に変更
    public static final ResourceKey<Registry<AbstractSpell>> SPELLS_KEY =
            ResourceKey.createRegistryKey(Main.id("spells"));

    // ★ AbstractAttackSpell から AbstractSpell に変更
    public static final DeferredRegister<AbstractSpell> SPELL_TYPES =
            DeferredRegister.create(SPELLS_KEY, Main.MODID);

    // ★ AbstractAttackSpell から AbstractSpell に変更
    public static final Supplier<IForgeRegistry<AbstractSpell>> REGISTRY =
            SPELL_TYPES.makeRegistry(() -> new RegistryBuilder<AbstractSpell>()
                    .setName(Main.id("spells"))
                    .disableSaving()
                    .disableSync()
            );

    public static void register(IEventBus bus) {
        SPELL_TYPES.register(bus);
    }

    // ★ 取得メソッドも AbstractSpell を返すように変更
    public static AbstractSpell get(ResourceLocation id) {
        return REGISTRY.get().getValue(id);
    }

    // == Attack Spells ==
    // ★ 以下すべて RegistryObject<AbstractSpell> に変更
    public static final RegistryObject<AbstractSpell> ZOLTRAAK = SPELL_TYPES.register("zoltraak", ZoltraakSpell::new);
    public static final RegistryObject<AbstractSpell> VOLLZANBEL = SPELL_TYPES.register("volzanbel", VolzanbelSpell::new);
    public static final RegistryObject<AbstractSpell> JUDDRAZILM = SPELL_TYPES.register("juddrazilm", JuddrazilmSpell::new);
    public static final RegistryObject<AbstractSpell> REELSEIDEN = SPELL_TYPES.register("reelseiden", ReelseidenSpell::new);
    public static final RegistryObject<AbstractSpell> JUBELADE = SPELL_TYPES.register("jubelade", JubeladeSpell::new);
    public static final RegistryObject<AbstractSpell> DORAGATE = SPELL_TYPES.register("doragate", DoragateSpell::new);
    public static final RegistryObject<AbstractSpell> NEPHTEAR = SPELL_TYPES.register("nephtear", NephtearSpell::new);
    public static final RegistryObject<AbstractSpell> WALDGOSE = SPELL_TYPES.register("waldgose", WaldgoseSpell::new);
    public static final RegistryObject<AbstractSpell> DAOSDORG = SPELL_TYPES.register("daosdorg", DaosdorgSpell::new);
    public static final RegistryObject<AbstractSpell> CATASTRAVIA = SPELL_TYPES.register("catastravia", CatastraviaSpell::new);
    public static final RegistryObject<AbstractSpell> REAMSTROHA = SPELL_TYPES.register("reamstroha", ReamstrohaSpell::new);

    // == Support Spells ==
    public static final RegistryObject<AbstractSpell> DEFENSIVE_MAGIC = SPELL_TYPES.register("defensive_magic", DefensiveMagicSpell::new);
    public static final RegistryObject<AbstractSpell> SORGANEIL = SPELL_TYPES.register("sorganeil", SorganeilSpell::new);
    public static final RegistryObject<AbstractSpell> JILWER = SPELL_TYPES.register("jilwer", JilwerSpell::new);
    public static final RegistryObject<AbstractSpell> FLIGHT_MAGIC = SPELL_TYPES.register("flight_magic", FlightMagicSpell::new);

    // == DEMON Spells ==
    public static final RegistryObject<AbstractSpell> BALTERIE = SPELL_TYPES.register("balterie", BalterieSpell::new);
    public static final RegistryObject<AbstractSpell> DIAGOLDZE = SPELL_TYPES.register("diagoldze", DiagoldzeSpell::new);
    public static final RegistryObject<AbstractSpell> ANSEHELSCHELLA = SPELL_TYPES.register("ansehelschella", AnsehelschellaSpell::new);

    // == Goddess Spells ==
    public static final RegistryObject<AbstractSpell> THREE_SPEARS_OF_THE_GODDESS = SPELL_TYPES.register("three_spears_of_the_goddess", ThreeSpearsOfTheGoddessSpell::new);
    public static final RegistryObject<AbstractSpell> AWAKENING_SPELL = SPELL_TYPES.register("awakening_spell", AwakeningSpell::new);

    // == Folk Spells ==
    public static final RegistryObject<AbstractSpell> FLOWER_FIELD = SPELL_TYPES.register("flower_field", FlowerFieldSpell::new);

}