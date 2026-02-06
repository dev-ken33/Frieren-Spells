package dev.ken.frieren_spells.util;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class CurvePath {

    /** 直線：始点と終点を含む count 点 */
    public static List<Vec3> line(Vec3 start, Vec3 end, int count) {
        int n = Math.max(2, count);
        List<Vec3> pts = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double t = (double) i / (n - 1);
            pts.add(start.lerp(end, t));
        }
        return pts;
    }

    /** 三次ベジエ：軽量版（中間Vec3生成を減らす） */
    public static List<Vec3> bezier(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, int count) {
        int n = Math.max(2, count);
        List<Vec3> pts = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double t = (double) i / (n - 1);
            double u = 1.0 - t;
            double uu = u * u, tt = t * t;
            double w0 = uu * u;         // (1-t)^3
            double w1 = 3 * uu * t;     // 3(1-t)^2 t
            double w2 = 3 * u * tt;     // 3(1-t) t^2
            double w3 = tt * t;         // t^3

            double x = p0.x * w0 + p1.x * w1 + p2.x * w2 + p3.x * w3;
            double y = p0.y * w0 + p1.y * w1 + p2.y * w2 + p3.y * w3;
            double z = p0.z * w0 + p1.z * w1 + p2.z * w2 + p3.z * w3;

            pts.add(new Vec3(x, y, z));
        }
        return pts;
    }

    /** 三次ベジエ：等距離サンプリング（見かけ速度を均一化） */
    public static List<Vec3> bezierEquidistant(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double step) {
        // 1) 粗取り
        int rough = 128;
        List<Vec3> r = bezier(p0, p1, p2, p3, rough);
        double[] acc = new double[rough];
        acc[0] = 0.0;
        for (int i = 1; i < rough; i++) acc[i] = acc[i - 1] + r.get(i).distanceTo(r.get(i - 1));
        double total = acc[rough - 1];
        if (total < 1e-9) return List.of(p0, p3);

        // 2) 等間隔で距離 s を取り、二分探索で t を逆参照
        int n = Math.max(2, (int) Math.ceil(total / Math.max(1e-3, step)) + 1);
        List<Vec3> out = new ArrayList<>(n);
        out.add(r.get(0));
        for (int k = 1; k < n - 1; k++) {
            double s = step * k;
            int lo = 0, hi = rough - 1;
            while (lo + 1 < hi) {
                int mid = (lo + hi) >>> 1;
                if (acc[mid] < s) lo = mid; else hi = mid;
            }
            double seg = acc[hi] - acc[lo];
            double tt = (seg < 1e-9) ? 0.0 : (s - acc[lo]) / seg;
            out.add(r.get(lo).lerp(r.get(hi), tt));
        }
        out.add(r.get(rough - 1));
        return out;
    }

    /** 曲がり具合を簡単に決める制御点自動生成（安全版） */
    public static BezierControls curvedControls(Vec3 start, Vec3 end, Vec3 forward, double bend, double push) {
        Vec3 dir = end.subtract(start);
        double len = dir.length();
        if (len < 1e-8) return new BezierControls(start, end); // 同一点ガード
        dir = dir.scale(1.0 / len); // normalize

        Vec3 side = dir.cross(forward);
        double sLen = side.length();
        if (sLen < 1e-8) side = dir.cross(new Vec3(0, 1, 0)); // フォールバック
        sLen = side.length();
        if (sLen < 1e-8) side = new Vec3(1, 0, 0);            // それでもダメならX軸
        else side = side.scale(1.0 / sLen);                   // normalize

        Vec3 c1 = start.add(dir.scale(len * 0.35)).add(side.scale(bend * len));
        Vec3 c2 = end.subtract(dir.scale(len * 0.35)).add(side.scale(bend * len * push));
        return new BezierControls(c1, c2);
    }

    // ===== ここから追加：ランダム方向＆地面に刺さりづらい版 =====

    /**
     * ランダムな上下左右から“膨らませ”、下向き過多を抑え、地面クリアランスも確保する制御点生成。
     *
     * @param bend         横への膨らみ係数（0.2〜0.35あたり）
     * @param push         終端側の膨らみ比（0.6〜0.9）
     * @param upBias       上向きバイアス（0.0〜0.6）上に寄せたいほど大きく
     * @param maxDownTilt  下降許容量（0.0〜0.6）負のY成分の下限（例 0.28 → 真下30%まで）
     * @param clearance    地面との最低クリアランス（m）（例 0.8）
     * @param level        レイ判定用
     * @param rand         ランダムソース（level.random でOK）
     */
    public static BezierControls curvedControlsRandom(
            Vec3 start, Vec3 end, Vec3 forward,
            double bend, double push,
            double upBias, double maxDownTilt, double clearance,
            Level level, RandomSource rand
    ){
        Vec3 dir = end.subtract(start);
        double len = dir.length();
        if (len < 1e-8) return new BezierControls(start, end);
        dir = dir.scale(1.0/len);

        // 直交基底（right, up）を作る
        Vec3 anyUp = Math.abs(forward.y) < 0.99 ? new Vec3(0,1,0) : new Vec3(1,0,0);
        Vec3 right = dir.cross(anyUp);
        if (right.lengthSqr() < 1e-8) right = dir.cross(new Vec3(0,1,0));
        right = right.normalize();
        Vec3 up = right.cross(dir).normalize();

        // ランダム角で right/up の合成＝横方向
        double theta = rand.nextDouble() * Math.PI * 2.0;
        Vec3 side = right.scale(Math.cos(theta)).add(up.scale(Math.sin(theta)));

        // 上方向バイアス
        if (upBias > 0) side = side.add(0, upBias, 0).normalize();

        // 下向き成分の下限をカット
        if (side.y < -Math.abs(maxDownTilt)) {
            side = new Vec3(side.x, -Math.abs(maxDownTilt), side.z).normalize();
        }

        double L = len;
        Vec3 c1 = start.add(dir.scale(L * 0.35)).add(side.scale(bend * L));
        Vec3 c2 = end  .subtract(dir.scale(L * 0.35)).add(side.scale(bend * L * push));

        // クリアランス確保：中点付近が低すぎたら少し持ち上げ
        Vec3 mid = start.add(end).scale(0.5);
        double midY = bezierPointY(start, c1, c2, end, 0.5);
        double floorY = sampleGroundY(level, mid);
        if (!Double.isNaN(floorY)) {
            double need = floorY + clearance - midY;
            if (need > 0) {
                double lift = Math.min(need, Math.max(0.6, clearance));
                c1 = c1.add(0, lift, 0);
                c2 = c2.add(0, lift, 0);
            }
        }

        return new BezierControls(c1, c2);
    }

    // ベジエ上の任意 t における Y 座標のみ取得（軽量）
    private static double bezierPointY(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t){
        double u = 1-t, uu=u*u, tt=t*t;
        double w0 = uu*u, w1 = 3*uu*t, w2 = 3*u*tt, w3 = tt*t;
        return p0.y*w0 + p1.y*w1 + p2.y*w2 + p3.y*w3;
    }

    // 中点付近の地面Yを簡易サンプル（ヒットしなければ NaN）
    private static double sampleGroundY(Level level, Vec3 p){
        Vec3 from = p.add(0, 8, 0);
        Vec3 to   = p.add(0,-16,0);
        var hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().y : Double.NaN;
    }

    public record BezierControls(Vec3 c1, Vec3 c2) {}
}
