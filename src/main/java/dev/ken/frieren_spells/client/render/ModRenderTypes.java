package dev.ken.frieren_spells.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.ken.frieren_spells.common.Main;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public class ModRenderTypes extends RenderStateShard {
    // あなたが用意したテクスチャのパス
    public static final ResourceLocation MANA_AURA_TEXTURE =
            Main.id("textures/entity/mana_aura.png");

    // 魔力感知用のオーラレンダタイプ
    public static final RenderType MANA_AURA = RenderType.create(
            "mana_aura",
            DefaultVertexFormat.POSITION_TEX_COLOR, // 頂点、UV、色（シェーダーのin変数に対応）
            VertexFormat.Mode.QUADS,
            256,
            false,
            true, // 半透明を許可
            RenderType.CompositeState.builder()
                    // 1. 自作シェーダーの指定（後でModShadersクラスなどで定義）
                    .setShaderState(new ShaderStateShard(ModShaders::getAuraShader))

                    // 2. テクスチャの指定（ぼかしを入れない設定）
                    .setTextureState(new TextureStateShard(MANA_AURA_TEXTURE, false, false))

                    // 3. ブレンド設定：加算合成（LIGHTNING_TRANSPARENCYは白飛びしやすいので、よりマイルドな設定を自作）
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)

                    // 4. カリング：両面描画（オーラの内側に入っても見えるように）
                    .setCullState(NO_CULL)

                    // 5. 書き込みマスク：色のみ書き込み、奥行き(Depth)は書き込まない
                    // これにより、オーラが重なっても不自然な縁が出ず、背景が透けます
                    .setWriteMaskState(COLOR_WRITE)

                    // 6. 光源処理：エンティティ自身の明るさに左右されず、常に発光して見えるようにする
                    .setOverlayState(OVERLAY)
                    .createCompositeState(false)
    );

    // ダミーコンストラクタ
    public ModRenderTypes(String p_110161_, Runnable p_110162_, Runnable p_110163_) {
        super(p_110161_, p_110162_, p_110163_);
    }
}
