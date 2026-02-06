package dev.ken.frieren_spells.client.key;

import dev.ken.frieren_spells.common.Main;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.security.Key;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModKeys {
    private static final String CATEGORY = "key.categories."+ Main.MODID;

    public static final KeyMapping OPEN_INFO = new KeyMapping("key."+Main.MODID+".open_info",
            GLFW.GLFW_KEY_I, CATEGORY);
    public static final KeyMapping CAST_SPELL = new KeyMapping("key."+Main.MODID+".cast_spell",
            GLFW.GLFW_KEY_G, CATEGORY);
    public static final KeyMapping SPELL_WHEEL = new KeyMapping("key."+Main.MODID+".spell_wheel",
            GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping ATTACK_PATTERN = new KeyMapping("key."+Main.MODID+".attack_pattern",
            GLFW.GLFW_KEY_Z, CATEGORY);
    public static final KeyMapping DEFENSIVE_MAGIC = new KeyMapping("key."+Main.MODID+".defensive_magic",
            GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping MANA_MANIPULATION_SWITCH = new KeyMapping("key."+Main.MODID+".mana_manipulation",
            GLFW.GLFW_KEY_B, CATEGORY);
    public static final KeyMapping MANA_MANIPULATION_TOGGLE = new KeyMapping("key."+Main.MODID+".mana_manipulation_toggle",
            GLFW.GLFW_KEY_H, CATEGORY);


    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent e) {
        e.register(OPEN_INFO);
        e.register(CAST_SPELL);
        e.register(SPELL_WHEEL);
        e.register(ATTACK_PATTERN);
        e.register(DEFENSIVE_MAGIC);
        e.register(MANA_MANIPULATION_SWITCH);
        e.register(MANA_MANIPULATION_TOGGLE);
    }
    private ModKeys() {}
}
