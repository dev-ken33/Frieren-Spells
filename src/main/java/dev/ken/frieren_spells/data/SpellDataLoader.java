package dev.ken.frieren_spells.data;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import dev.ken.frieren_spells.common.Main;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

public class SpellDataLoader extends SimpleJsonResourceReloadListener {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static final SpellDataLoader INSTANCE = new SpellDataLoader();

    // 読み込んだデータを保持するマップ (キー：ファイル名由来のID, 値：データ)
    private final Map<ResourceLocation, SpellUpgradeData> spellDataMap = new HashMap<>();

    public SpellDataLoader() {
        super(GSON, "spells"); // data/frieren_spells/spells/ フォルダを読む
    }

    @Override
    protected void apply(@NotNull Map<ResourceLocation, JsonElement> jsonMap, @NotNull ResourceManager resourceManager, @NotNull ProfilerFiller profiler) {
        this.spellDataMap.clear();

        jsonMap.forEach((id, jsonElement) -> {
            try {
                // Gsonの力でJSONをそのままRecordにパース！
                SpellUpgradeData data = GSON.fromJson(jsonElement, SpellUpgradeData.class);

                this.spellDataMap.put(id, data);
                Main.LOGGER.info("Loaded spell upgrade data for: {}", id);

            } catch (Exception e) {
                Main.LOGGER.error("Failed to load spell upgrade data for {}: {}", id, e.getMessage());
            }
        });
    }

    // 外部からデータを取得するためのメソッド
    public SpellUpgradeData getSpellData(ResourceLocation id) {
        return this.spellDataMap.getOrDefault(id, SpellUpgradeData.EMPTY);
    }

    // サーバーからデータを送るためのJSON文字列を作る
    public String getSyncPayload() {
        // ResourceLocation のままだとGsonがエラーを起こすため、String に変換する
        Map<String, SpellUpgradeData> stringMap = new HashMap<>();
        for (Map.Entry<ResourceLocation, SpellUpgradeData> entry : this.spellDataMap.entrySet()) {
            stringMap.put(entry.getKey().toString(), entry.getValue());
        }
        return GSON.toJson(stringMap);
    }

    // クライアントで受け取って復元する
    public void loadFromSync(String jsonPayload) {
        this.spellDataMap.clear();
        try {
            // 一旦 String のキーとして Map を復元する
            java.lang.reflect.Type type = new TypeToken<Map<String, SpellUpgradeData>>(){}.getType();
            Map<String, SpellUpgradeData> syncedData = GSON.fromJson(jsonPayload, type);

            if (syncedData != null) {
                for (Map.Entry<String, SpellUpgradeData> entry : syncedData.entrySet()) {
                    // String を ResourceLocation に戻してマップに格納する
                    this.spellDataMap.put(new ResourceLocation(entry.getKey()), entry.getValue());
                }
            }
        } catch (Exception e) {
            Main.LOGGER.error("Failed to parse sync payload!", e);
        }
    }
}