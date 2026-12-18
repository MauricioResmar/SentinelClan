
package com.robrun.sentinel.vision;

public final class RobRunVisionConfig {

    private RobRunVisionConfig() {
    }

    /**
     * Mitad izquierda de la pantalla,
     * desde el 35% de altura hasta el borde inferior.
     */
    public static final RegionOfInterest CHAT_REGION =
            new RegionOfInterest(
                    0.0,
                    0.35,
                    0.50,
                    0.65
            );
}
