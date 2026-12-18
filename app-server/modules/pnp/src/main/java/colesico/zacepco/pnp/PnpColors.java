package colesico.zacepco.pnp;

final class PnpColors {

    static final int[] BLACK = {0, 0, 0};

    static final int[] WHITE = {255, 255, 255};

    private PnpColors() {
    }

    static int[] parse(String value, int[] fallback) {
        if (value == null) {
            return fallback;
        }

        String hex = value.trim();
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        } else if (hex.startsWith("0x") || hex.startsWith("0X")) {
            hex = hex.substring(2);
        }

        if (hex.length() == 3) {
            hex = "" + hex.charAt(0) + hex.charAt(0)
                    + hex.charAt(1) + hex.charAt(1)
                    + hex.charAt(2) + hex.charAt(2);
        }

        if (hex.length() != 6) {
            return fallback;
        }

        try {
            return new int[]{
                    Integer.parseInt(hex.substring(0, 2), 16),
                    Integer.parseInt(hex.substring(2, 4), 16),
                    Integer.parseInt(hex.substring(4, 6), 16)
            };
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
