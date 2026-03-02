package dev.ken.frieren_spells.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.registries.RegistryObject;

public class SoundUtil {

    // =================================================================
    //  サーバー・共通側用
    //  (魔法の発射音など、ワールド内の座標で鳴らし、周囲のプレイヤーにも聞こえる音)
    // =================================================================

    /**
     * 指定したエンティティの位置で音を鳴らします (SoundEvent版)。
     * @param entity 音の発生源となるエンティティ
     * @param sound 鳴らしたい音 (SoundEvents.GENERIC_EXPLODE など)
     * @param volume 音量 (1.0f が標準)
     * @param pitch 高さ (1.0f が標準)
     */
    public static void playAtEntity(Entity entity, SoundEvent sound, float volume, float pitch) {
        if (entity.level().isClientSide) return; // サーバー側でのみ実行

        // 第1引数を null にすると「その座標にいる全員（ただし発信者を除く）」ではなく、
        // サーバー処理としては「全員」にパケットを送る処理になります。
        // ※厳密には playSound の挙動は複雑ですが、Mobや魔法の音ならこれで周囲全員に聞こえます。
        entity.level().playSound(
                null,
                entity.getX(), entity.getY(), entity.getZ(),
                sound,
                SoundSource.PLAYERS,
                volume,
                pitch
        );
    }

    /**
     * 指定したエンティティの位置で音を鳴らします (RegistryObject版)。
     * Modで追加した音 (ModSounds.ZOLTRAAK_FIRE など) はこちらを使います。
     */
    public static void playAtEntity(Entity entity, RegistryObject<SoundEvent> sound, float volume, float pitch) {
        playAtEntity(entity, sound.get(), volume, pitch);
    }

    /**
     * ランダムなピッチで音を鳴らします (SoundEvent版)。
     * 連射する魔法などで、機械的な音になるのを防ぎます。
     */
    public static void playAtEntityRandomPitch(Entity entity, SoundEvent sound, float volume) {
        // 0.9f ~ 1.1f の間でランダムな高さを生成
        float randomPitch = 0.9f + entity.level().random.nextFloat() * 0.2f;
        playAtEntity(entity, sound, volume, randomPitch);
    }

    /**
     * ランダムなピッチで音を鳴らします (RegistryObject版)。
     */
    public static void playAtEntityRandomPitch(Entity entity, RegistryObject<SoundEvent> sound, float volume) {
        playAtEntityRandomPitch(entity, sound.get(), volume);
    }


    // =================================================================
    //  クライアント側用
    //  (GUI操作音や、自分だけに聞こえる通知音など)
    //  DistExecutorを使用し、サーバー側でクラッシュしないよう保護しています。
    // =================================================================

    /**
     * UI音として、減衰なしでプレイヤーに直接音を鳴らします (SoundEvent版)。
     * @param sound 鳴らしたい音
     * @param pitch 高さ
     */
    public static void playClientSound(SoundEvent sound, float pitch) {
        // クライアント側の場合のみ実行する安全な記述
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(sound, pitch)
            );
        });
    }

    /**
     * UI音として、減衰なしでプレイヤーに直接音を鳴らします (RegistryObject版)。
     * Modで追加した音はこちらを使います。
     */
    public static void playClientSound(Holder.Reference<SoundEvent> sound, float pitch) {
        // RegistryObject.get() は共通コードで呼んでも安全ですが、念のためDistExecutor内で処理します
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(sound.get(), pitch)
            );
        });
    }

    public static void playClientSound(Holder.Reference<SoundEvent> sound, float volume, float pitch) {
        // RegistryObject.get() は共通コードで呼んでも安全ですが、念のためDistExecutor内で処理します
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            // forUI() は音量を変えられないため、詳細なコンストラクタを使います
            Minecraft.getInstance().getSoundManager().play(
                    new SimpleSoundInstance(
                            sound.get().getLocation(),       // 音のリソースID
                            SoundSource.MASTER,              // カテゴリ (UI音は通常MASTERかVOICE)
                            volume,                          // ★ここで音量を指定
                            pitch,                           // ピッチ
                            RandomSource.create(),           // ランダムソース
                            false,                           // ループなし
                            0,                               // 遅延なし
                            SoundInstance.Attenuation.NONE,  // ★重要: NONEにすると距離減衰しない(UI音になる)
                            0.0, 0.0, 0.0,                   // 座標 (UIなので関係なし)
                            true                             // 相対座標
                    )
            );
        });
    }
    public static void playClientSound(SoundEvent sound, float volume, float pitch) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            Minecraft.getInstance().getSoundManager().play(
                    new SimpleSoundInstance(
                            sound.getLocation(),             // SoundEventから直接Locationを取得
                            SoundSource.MASTER,
                            volume,
                            pitch,
                            RandomSource.create(),
                            false,
                            0,
                            SoundInstance.Attenuation.NONE,
                            0.0, 0.0, 0.0,
                            true
                    )
            );
        });
    }

    /**
     * バニラの「ボタンクリック音」を鳴らすショートカットです。
     * 1.0f の標準的な高さで再生します。
     */
    public static void playButtonClick() {
        playClientSound(SoundEvents.UI_BUTTON_CLICK, 2.0f,1.0f);
    }
}