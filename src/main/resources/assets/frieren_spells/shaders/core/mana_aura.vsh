#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float GameTime; // Minecraftから自動で渡される時間
uniform float Fluctuation; // 揺らぎの強さ（Javaから渡す）

out vec2 texCoord0;
out vec4 vertexColor;

void main() {
    vec3 pos = Position;

    // 1. 曲線的な揺れを作る
    // 高さ(Position.y)に応じてサイン波で横にずらす
    float speed = GameTime * 1200.0; // 揺れの速さ
    float wave = sin(pos.y * 4.0 + speed) * Fluctuation;
    pos.x += wave;
    pos.z += wave;

    // 2. 呼吸するように少しだけ膨張させる
    float swell = sin(speed * 0.5) * 0.02;
    pos.x *= (1.0 + swell);
    pos.z *= (1.0 + swell);

    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    texCoord0 = UV0;
    vertexColor = Color;
}