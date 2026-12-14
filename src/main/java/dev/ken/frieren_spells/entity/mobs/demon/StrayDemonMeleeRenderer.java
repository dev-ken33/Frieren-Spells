package dev.ken.frieren_spells.entity.mobs.demon;

// ★ エンティティのインポートパスはご自身の環境に合わせて確認・修正してください
import dev.ken.frieren_spells.entity.demon.StrayDemonMeleeModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

// ★ GeoEntityRendererを継承し、先ほど作った素手魔族エンティティを指定します
public class StrayDemonMeleeRenderer extends GeoEntityRenderer<StrayDemonMeleeEntity> {

    public StrayDemonMeleeRenderer(EntityRendererProvider.Context renderManager) {
        // 先ほど作成したモデルクラス（StrayDemonMeleeModel）をここで紐づけます
        super(renderManager, new StrayDemonMeleeModel());

        // 足元に落ちる影の大きさを設定します（バニラのゾンビは0.5fくらいです。少し大きめにしています）
        this.shadowRadius = 0.6f;
    }

    // ※今回は「素手」なのでアイテムを持たせる BlockAndItemGeoLayer は追加していません。
    // 今後、剣を持たせる派生魔族を作るときは、ここにフェルンと同じレイヤー追加のコードを書きます！
}