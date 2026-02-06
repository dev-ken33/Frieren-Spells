package dev.ken.frieren_spells.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.ken.frieren_spells.common.Main;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;

@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModShaders {
    private static ShaderInstance auraShader;

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        // assets/frieren_spells/shaders/core/mana_aura.vsh と .fsh を読み込む
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                        Main.id("mana_aura"),
                DefaultVertexFormat.POSITION_TEX_COLOR), (instance) -> {
            auraShader = instance;
        });
    }

    public static ShaderInstance getAuraShader() {
        return auraShader;
    }
}