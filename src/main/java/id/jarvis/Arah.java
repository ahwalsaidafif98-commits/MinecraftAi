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

    /** Arah kasar untuk chat: melenceng sedikit tetap dianggap lurus. */
    public static String ringkas(double dx, double dz, float yaw) {
        return switch (sektor(dx, dz, yaw)) {
            case 2, 3 -> "belok kanan";
            case 4 -> "putar balik";
            case 5, 6 -> "belok kiri";
            default -> "maju terus";
        };
    }

    private static int sektor(double dx, double dz, float yaw) {
        double target = Math.toDegrees(Math.atan2(-dx, dz));
        return (int) Math.floorMod(Math.round((target - yaw) / 45.0), 8L);
    }
}
