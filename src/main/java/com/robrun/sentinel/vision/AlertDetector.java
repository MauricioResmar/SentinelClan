
package com.robrun.sentinel.vision;

import org.opencv.core.Core;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint;
import org.opencv.core.Point;
import org.opencv.core.Rect;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;

import java.awt.image.BufferedImage;
import java.awt.image.WritableRaster;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class AlertDetector {

    private final AlertDetectionConfig config;

    /**
     * Constructor por defecto.
     * Utiliza la configuración inicial del detector.
     */
    public AlertDetector() {
        this(AlertDetectionConfig.defaultConfig());
    }

    /**
     * Constructor que permite inyectar una configuración personalizada.
     */
    public AlertDetector(AlertDetectionConfig config) {
        this.config = Objects.requireNonNull(
                config,
                "La configuración no puede ser null"
        );

        OpenCvRuntime.load();
    }

    public List<AlertCandidate> detect(BufferedImage image) {
        return analyze(image).candidates();
    }

    public AlertDetectionResult analyze(BufferedImage image) {

        if (image == null) {
            throw new IllegalArgumentException(
                    "La imagen no puede ser null"
            );
        }

        Mat source = toMat(image);
        Mat hsv = new Mat();
        Mat lowerRedMask = new Mat();
        Mat upperRedMask = new Mat();
        Mat mask = new Mat();

        Mat kernel = Imgproc.getStructuringElement(
                Imgproc.MORPH_RECT,
                new Size(
                        config.kernelWidth(),
                        config.kernelHeight()
                )
        );

        Mat contourInput = new Mat();
        Mat hierarchy = new Mat();

        List<MatOfPoint> contours = new ArrayList<>();

        try {
            Imgproc.cvtColor(
                    source,
                    hsv,
                    Imgproc.COLOR_BGR2HSV
            );

            // Primer rango de rojo.
            Core.inRange(
                    hsv,
                    new Scalar(
                            config.lowerHue1(),
                            config.minSaturation(),
                            config.minValue()
                    ),
                    new Scalar(
                            config.upperHue1(),
                            config.maxSaturation(),
                            config.maxValue()
                    ),
                    lowerRedMask
            );

            // Segundo rango de rojo.
            Core.inRange(
                    hsv,
                    new Scalar(
                            config.lowerHue2(),
                            config.minSaturation(),
                            config.minValue()
                    ),
                    new Scalar(
                            config.upperHue2(),
                            config.maxSaturation(),
                            config.maxValue()
                    ),
                    upperRedMask
            );

            Core.bitwise_or(
                    lowerRedMask,
                    upperRedMask,
                    mask
            );

            Imgproc.morphologyEx(
                    mask,
                    mask,
                    Imgproc.MORPH_CLOSE,
                    kernel
            );

            // findContours puede modificar la imagen recibida.
            // Trabajamos sobre una copia.
            mask.copyTo(contourInput);

            Imgproc.findContours(
                    contourInput,
                    contours,
                    hierarchy,
                    Imgproc.RETR_EXTERNAL,
                    Imgproc.CHAIN_APPROX_SIMPLE
            );

            List<AlertCandidate> candidates = new ArrayList<>();

            for (MatOfPoint contour : contours) {

                double area = Imgproc.contourArea(contour);

                if (area < config.minArea()) {
                    continue;
                }

                Rect rectangle = Imgproc.boundingRect(contour);

                double aspectRatio =
                        (double) rectangle.width / rectangle.height;

                if (aspectRatio < config.minAspectRatio()) {
                    continue;
                }

                candidates.add(new AlertCandidate(
                        rectangle.x,
                        rectangle.y,
                        rectangle.width,
                        rectangle.height
                ));
            }

            BufferedImage binaryMask = toBufferedImage(mask);

            return new AlertDetectionResult(
                    binaryMask,
                    candidates
            );

        } finally {
            source.release();
            hsv.release();
            lowerRedMask.release();
            upperRedMask.release();
            mask.release();
            kernel.release();
            contourInput.release();
            hierarchy.release();

            for (MatOfPoint contour : contours) {
                contour.release();
            }
        }
    }

    private Mat toMat(BufferedImage image) {

        int width = image.getWidth();
        int height = image.getHeight();

        byte[] pixels = new byte[width * height * 3];

        int index = 0;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                int rgb = image.getRGB(x, y);

                // OpenCV recibe los canales en orden BGR.
                pixels[index++] = (byte) (rgb & 0xFF);
                pixels[index++] = (byte) ((rgb >> 8) & 0xFF);
                pixels[index++] = (byte) ((rgb >> 16) & 0xFF);
            }
        }

        Mat mat = new Mat(
                height,
                width,
                org.opencv.core.CvType.CV_8UC3
        );

        mat.put(0, 0, pixels);

        return mat;
    }

    private BufferedImage toBufferedImage(Mat mask) {

        int width = mask.cols();
        int height = mask.rows();

        byte[] pixels = new byte[width * height];

        mask.get(0, 0, pixels);

        BufferedImage image = new BufferedImage(
                width,
                height,
                BufferedImage.TYPE_BYTE_GRAY
        );

        WritableRaster raster = image.getRaster();

        raster.setDataElements(
                0,
                0,
                width,
                height,
                pixels
        );

        return image;
    }
}
