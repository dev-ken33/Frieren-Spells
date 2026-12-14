package dev.ken.frieren_spells.util;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class JuddrazilmMath {

    public static List<Vec3> generateZigZagPoints(Vec3 start, Vec3 end, double visibleDist, float deviation, long seed) {
        Vec3 mainDir = end.subtract(start);
        double totalDistance = mainDir.length();

        if (totalDistance < 0.1) {
            return List.of(start, end);
        }

        Vec3 normalizedDir = mainDir.normalize();
        Random random = new Random(seed);
        int controlPointCount = Math.max(4, (int)(totalDistance / 1.5) + 2);

        // 1. 「始点」から「終点」までの絶対ブレないジグザグの道を作成
        List<Vec3> fullPath = new ArrayList<>();
        fullPath.add(start);

        for (int i = 1; i < controlPointCount - 1; i++) {
            float ratio = (float) i / (controlPointCount - 1);
            Vec3 basePoint = start.add(normalizedDir.scale(totalDistance * ratio));
            Vec3 offset = getRandomSphericalOffset(normalizedDir, deviation, random);
            float convergence = 1.0f - ratio;
            fullPath.add(basePoint.add(offset.scale(convergence)));
        }
        fullPath.add(end);

        // 2. 描画したい距離（雷の先端）が終点を超えていれば、そのまま全ルートを返す
        if (visibleDist >= totalDistance) {
            return fullPath;
        }

        // 3. ルートの上を「なぞる」ようにカットする
        List<Vec3> trimmedPath = new ArrayList<>();
        trimmedPath.add(start);

        for (int i = 0; i < fullPath.size() - 1; i++) {
            Vec3 p1 = fullPath.get(i);
            Vec3 p2 = fullPath.get(i + 1);

            double proj1 = p1.subtract(start).dot(normalizedDir);
            double proj2 = p2.subtract(start).dot(normalizedDir);

            if (proj2 <= visibleDist) {
                // 完全に通過した区間
                trimmedPath.add(p2);
            } else {
                // 今まさに雷の先端が走っている区間
                double diff = proj2 - proj1;
                if (diff > 0) {
                    double fraction = (visibleDist - proj1) / diff;
                    fraction = Math.max(0.0, Math.min(1.0, fraction));
                    trimmedPath.add(p1.add(p2.subtract(p1).scale(fraction)));
                } else {
                    trimmedPath.add(p2);
                }
                break; // 先端まで描いたので終了
            }
        }

        return trimmedPath;
    }

    private static Vec3 getRandomSphericalOffset(Vec3 direction, float deviation, Random random) {
        Vec3 up = new Vec3(0, 1, 0);
        if (Math.abs(direction.dot(up)) > 0.9) up = new Vec3(1, 0, 0);

        Vec3 right = direction.cross(up).normalize();
        Vec3 vUp = direction.cross(right).normalize();

        double offsetRight = random.nextGaussian() * deviation * 0.8;
        double offsetUp = random.nextGaussian() * deviation * 0.8;
        Vec3 offsetPlane = right.scale(offsetRight).add(vUp.scale(offsetUp));

        double angle = (random.nextDouble() * 2.0 - 1.0) * Math.PI;

        Vector3f axis = new Vector3f((float) direction.x, (float) direction.y, (float) direction.z);
        Quaternionf rotation = new Quaternionf().fromAxisAngleRad(axis, (float) angle);
        Vector3f rotatedOffset = new Vector3f((float) offsetPlane.x, (float) offsetPlane.y, (float) offsetPlane.z);
        rotatedOffset.rotate(rotation);

        return new Vec3(rotatedOffset.x(), rotatedOffset.y(), rotatedOffset.z());
    }
}