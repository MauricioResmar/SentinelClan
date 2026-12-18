
package com.robrun.sentinel;

import com.robrun.sentinel.capture.ScreenCaptureService;
import com.robrun.sentinel.storage.StorageConfig;

public class SentinelApplication {

    public static void main(String[] args) {

        // Ejecución normal: procesamiento en memoria
        // y persistencia selectiva de evidencias.
        StorageConfig storageConfig =
                StorageConfig.productionDefaults();

        ScreenCaptureService captureService =
                new ScreenCaptureService(storageConfig);

        Runtime.getRuntime().addShutdownHook(
                new Thread(
                        captureService::stop,
                        "sentinel-shutdown"
                )
        );

        captureService.start();

        System.out.println("Sentinel iniciado.");
        System.out.println("Modo: " + storageConfig.mode());
        System.out.println(
                "Captura inmediata y luego cada 15 segundos."
        );
        System.out.println(
                "Presiona Ctrl+C para detener la aplicación."
        );
    }
}
