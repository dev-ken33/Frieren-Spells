package dev.ken.frieren_spells.api.spell;

import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.spell.JuddrazilmSpell;
import dev.ken.frieren_spells.spell.VolzanbelSpell;
import dev.ken.frieren_spells.spell.zoltraak.ZoltraakSpell;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

import java.util.function.Supplier;

public class SpellRegistry {

    public static final ResourceKey<Registry<AbstractSpell>> SPELLS_KEY =
            ResourceKey.createRegistryKey(Main.id("spells"));


    public static final DeferredRegister<AbstractSpell> SPELL_TYPES =
            DeferredRegister.create(SPELLS_KEY, Main.MODID); // <AbstractSpell>

    public static final Supplier<IForgeRegistry<AbstractSpell>> REGISTRY =
            SPELL_TYPES.makeRegistry(() -> new RegistryBuilder<AbstractSpell>()
                    .setName(Main.id("spells"))
                    .disableSaving()
                    .disableSync()
            );

    public static void register(IEventBus bus) {
        SPELL_TYPES.register(bus);
    }

    public static AbstractSpell get(ResourceLocation id) {
        return REGISTRY.get().getValue(id);
    }

    // == Attack Spells ==

    public static final RegistryObject<AbstractSpell> ZOLTRAAK = SPELL_TYPES.register("zoltraak", ZoltraakSpell::new);

    public static final RegistryObject<AbstractSpell> VOLLZANBEL = SPELL_TYPES.register("volzanbel", VolzanbelSpell::new);

    public static final RegistryObject<AbstractSpell> JUDDRAZILM = SPELL_TYPES.register("juddrazilm", JuddrazilmSpell::new);

    public static final RegistryObject<AbstractSpell> REELSEIDEN = SPELL_TYPES.register("reelseiden", JuddrazilmSpell::new);

    public static final RegistryObject<AbstractSpell> JUBELADE = SPELL_TYPES.register("jubelade", ZoltraakSpell::new);

    public static final RegistryObject<AbstractSpell> DORAGATE = SPELL_TYPES.register("doragate", JuddrazilmSpell::new);

    public static final RegistryObject<AbstractSpell> NEPHTEAR = SPELL_TYPES.register("nephtear", VolzanbelSpell::new);

    public static final RegistryObject<AbstractSpell> WALDGOSE = SPELL_TYPES.register("waldgose", VolzanbelSpell::new);

    public static final RegistryObject<AbstractSpell> DAOSDORG = SPELL_TYPES.register("daosdorg", ZoltraakSpell::new);

    public static final RegistryObject<AbstractSpell> CATASTRAVIA = SPELL_TYPES.register("catastravia", ZoltraakSpell::new);

    public static final RegistryObject<AbstractSpell> REAMSTROHA = SPELL_TYPES.register("reamstroha", JuddrazilmSpell::new);


    // == Defence Spells ==
    public static final RegistryObject<AbstractSpell> DEFENSIVE_MAGIC = SPELL_TYPES.register("defensive_magic", ZoltraakSpell::new);



    // == Support Spells ==

    public static final RegistryObject<AbstractSpell> SORGANEIL = SPELL_TYPES.register("sorganeil", ZoltraakSpell::new);

    public static final RegistryObject<AbstractSpell> JILWER = SPELL_TYPES.register("jilwer", VolzanbelSpell::new);

    public static final RegistryObject<AbstractSpell> FLYING_MAGIC = SPELL_TYPES.register("flying_magic", VolzanbelSpell::new);

    // == DEMON Spells ==

    public static final RegistryObject<AbstractSpell> BALTERIE = SPELL_TYPES.register("balterie", JuddrazilmSpell::new);

    public static final RegistryObject<AbstractSpell> DIAGOLDZE = SPELL_TYPES.register("diagoldze", ZoltraakSpell::new);

    public static final RegistryObject<AbstractSpell> ANSEHELSCHELLA = SPELL_TYPES.register("ansehelschella", ZoltraakSpell::new);

    // == Goddess Spells ==

    public static final RegistryObject<AbstractSpell> THREE_SPEARS_OF_THE_GODDESS = SPELL_TYPES.register("three_spears_of_the_goddess", ZoltraakSpell::new);

    public static final RegistryObject<AbstractSpell> AWAKENING_SPELL = SPELL_TYPES.register("awakening_spell", ZoltraakSpell::new);






}
