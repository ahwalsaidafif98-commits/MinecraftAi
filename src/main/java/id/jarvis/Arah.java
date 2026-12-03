package id.jarvis;

/** Panah menuju target, relatif terhadap arah pandang pemain. */
public final class Arah {
    private static final String[] PANAH = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    private static final String[] KATA = {"maju lurus ke depan", "maju agak ke kanan", "belok kanan",
        "putar ke kanan belakang", "putar balik", "putar ke kiri belakang", "belok kiri", "maju agak ke kiri"};

    private Arah() {
    }

    /** yaw Minecraft: 0 = +Z, 90 = -X */
    public static String panah(double dx, double dz, float yaw) {
        return PANAH[sektor(dx, dz, yaw)];
    }

    public static String kata(double dx, double dz, float yaw) {
        return KATA[sektor(dx, dz, yaw)];
    }

    private static int sektor(double dx, double dz, float yaw) {
        double target = Math.toDegrees(Math.atan2(-dx, dz));
        return (int) Math.floorMod(Math.round((target - yaw) / 45.0), 8L);
    }
}
