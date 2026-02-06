#version 150

uniform sampler2D Sampler0;
uniform float GameTime;
uniform float ManaLevel; // 魔力量（Javaから渡す）

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec2 uv = texCoord0;

    // 1. 垂直スクロール（下から上へ噴き出す勢い）
    // ManaLevelが高いほど噴き出す速度を上げる
    float scrollSpeed = 0.5 + (ManaLevel * 2.0);
    uv.y -= GameTime * 1000.0 * scrollSpeed;

    // 2. テクスチャ内の光の筋をさらに歪ませる（揺らぎ）
    uv.x += sin(uv.y * 10.0 + GameTime * 1000.0) * 0.02;

    // 3. テクスチャから色を取得
    vec4 color = texture(Sampler0, uv);

    // 4. 魔力の色調整（薄水色を強調）と透明度
    // vertexColor.a は RenderLivingEvent で渡した透明度
    vec4 finalColor = color * vertexColor;

    // 魔力量に応じて発光強度を上げる
    finalColor.rgb *= (1.0 + ManaLevel * 0.5);

    // アルファ値が低すぎる部分は描画しない（視界確保）
    if (finalColor.a < 0.1) discard;

    fragColor = finalColor;
}