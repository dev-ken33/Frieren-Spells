package dev.ken.frieren_spells.api.caps.status;

public class EffectiveStatus {

    // ==========================================
    // 1. 生存・リソース系
    // ==========================================
    private float maxHealth;
    private float maxMana;
    private float manaRegen;
    private float maxStamina;
    private float staminaRegen;

    // ==========================================
    // 2. 魔法戦闘系
    // ==========================================
    private float magicAttack;
    private float magicDefense;
    private float castTimeReduction; // 例: 0.1f = 10%短縮
    private float cooldownReduction; // 例: 0.1f = 10%短縮
    private float manaCostReduction; // 例: 0.1f = 10%削減

    // ==========================================
    // 3. 物理戦闘・機動系
    // ==========================================
    private float physicalAttack;
    private float physicalDefense;
    private float movementSpeed;
    private float jumpStrength;
    private float physicalCritRate;   // 原神ベース: 0.05f (5%)
    private float physicalCritDamage; // 原神ベース: 0.50f (50%)

    public EffectiveStatus() {
        // インスタンス化された時にベース値で初期化
        resetToBase();
    }

    /**
     * 種族や職業の補正がかかる前の、全キャラクター共通の「素のステータス」にリセットします。
     */
    public void resetToBase() {
        // 生存・リソース系
        this.maxHealth = 20.0f;    // マイクラの初期体力（ハート10個）
        this.maxMana = 100.0f;     // 人間や戦士の最低保証マナ（後で種族・職業で上書き）
        this.manaRegen = 1.0f;     // 秒間1マナ回復
        this.maxStamina = 100.0f;  // スタミナの初期値
        this.staminaRegen = 5.0f;  // 秒間5スタミナ回復

        // 魔法戦闘系
        this.magicAttack = 0.0f;
        this.magicDefense = 0.0f;
        this.castTimeReduction = 0.0f;
        this.cooldownReduction = 0.0f;
        this.manaCostReduction = 0.0f;

        // 物理戦闘・機動系
        this.physicalAttack = 1.0f;    // マイクラの素手ダメージ初期値
        this.physicalDefense = 0.0f;   // マイクラの素の防具値
        this.movementSpeed = 0.1f;     // マイクラのプレイヤー基本歩行速度
        this.jumpStrength = 0.42f;     // マイクラの基本ジャンプ力（ブロック約1.2個分）


        // 会心系（原神リスペクト）
        this.physicalCritRate = 0.05f;   // 初期会心率 5%
        this.physicalCritDamage = 0.50f; // 初期会心ダメージ 50% (+0.5倍)
    }

    // ==========================================
    // ゲッター＆セッター (必要に応じて追加)
    // ==========================================
    public float getMaxHealth() { return maxHealth; }
    public void setMaxHealth(float maxHealth) { this.maxHealth = maxHealth; }
    public void addMaxHealth(float amount) { this.maxHealth += amount; }

    public float getMaxMana() { return maxMana; }
    public void setMaxMana(float maxMana) { this.maxMana = maxMana; }
    public void addMaxMana(float amount) { this.maxMana += amount; }

    public float getManaRegen() { return manaRegen; }
    public void setManaRegen(float manaRegen) { this.manaRegen = manaRegen; }
    public void addManaRegen(float amount) { this.manaRegen += amount; }

    public float getMaxStamina() { return maxStamina; }
    public void setMaxStamina(float maxStamina) { this.maxStamina = maxStamina; }
    public void addMaxStamina(float amount) { this.maxStamina += amount; }

    public float getStaminaRegen() { return staminaRegen; }
    public void setStaminaRegen(float staminaRegen) { this.staminaRegen = staminaRegen; }
    public void addStaminaRegen(float amount) { this.staminaRegen += amount; }

    public float getMagicAttack() { return magicAttack; }
    public void setMagicAttack(float magicAttack) { this.magicAttack = magicAttack; }
    public void addMagicAttack(float amount) { this.magicAttack += amount; }

    public float getMagicDefense() { return magicDefense; }
    public void setMagicDefense(float magicDefense) { this.magicDefense = magicDefense; }
    public void addMagicDefense(float amount) { this.magicDefense += amount; }

    public float getCastTimeReduction() { return castTimeReduction; }
    public void setCastTimeReduction(float castTimeReduction) { this.castTimeReduction = castTimeReduction; }
    public void addCastTimeReduction(float amount) { this.castTimeReduction += amount; }

    public float getCooldownReduction() { return cooldownReduction; }
    public void setCooldownReduction(float cooldownReduction) { this.cooldownReduction = cooldownReduction; }
    public void addCooldownReduction(float amount) { this.cooldownReduction += amount; }

    public float getManaCostReduction() { return manaCostReduction; }
    public void setManaCostReduction(float manaCostReduction) { this.manaCostReduction = manaCostReduction; }
    public void addManaCostReduction(float amount) { this.manaCostReduction += amount; }

    public float getPhysicalAttack() { return physicalAttack; }
    public void setPhysicalAttack(float physicalAttack) { this.physicalAttack = physicalAttack; }
    public void addPhysicalAttack(float amount) { this.physicalAttack += amount; }

    public float getPhysicalDefense() { return physicalDefense; }
    public void setPhysicalDefense(float physicalDefense) { this.physicalDefense = physicalDefense; }
    public void addPhysicalDefense(float amount) { this.physicalDefense += amount; }

    public float getMovementSpeed() { return movementSpeed; }
    public void setMovementSpeed(float movementSpeed) { this.movementSpeed = movementSpeed; }
    public void addMovementSpeed(float amount) { this.movementSpeed += amount; }

    public float getJumpStrength() { return jumpStrength; }
    public void setJumpStrength(float jumpStrength) { this.jumpStrength = jumpStrength; }
    public void addJumpStrength(float amount) { this.jumpStrength += amount; }

    public float getPhysicalCritRate() { return physicalCritRate; }
    public void setPhysicalCritRate(float physicalCritRate) { this.physicalCritRate = physicalCritRate; }
    public void addPhysicalCritRate(float amount) { this.physicalCritRate += amount; }

    public float getPhysicalCritDamage() { return physicalCritDamage; }
    public void setPhysicalCritDamage(float physicalCritDamage) { this.physicalCritDamage = physicalCritDamage; }
    public void addPhysicalCritDamage(float amount) { this.physicalCritDamage += amount; }
}