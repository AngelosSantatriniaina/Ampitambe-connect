package mg.ampitambe.connect.common.storage;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import mg.ampitambe.connect.common.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Re-encode toute image reçue en JPEG : vérifie que le contenu est réellement une image (pas seulement l'extension),
 * supprime les métadonnées (EXIF/GPS), borne les dimensions et la taille finale (2 Mo).
 */
@Component
public class ImageProcessor {

    public static final long MAX_INPUT_BYTES = 8L * 1024 * 1024;
    public static final int MAX_OUTPUT_BYTES = 2 * 1024 * 1024;
    private static final int MAX_SIDE = 1600;
    private static final long MAX_PIXELS = 40_000_000L;

    public byte[] toJpeg(byte[] input) {
        if (input == null || input.length == 0 || input.length > MAX_INPUT_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "IMAGE_INVALID", "Image absente ou trop volumineuse.");
        }
        try {
            var iis = ImageIO.createImageInputStream(new ByteArrayInputStream(input));
            var readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "IMAGE_INVALID", "Le fichier n'est pas une image valide.");
            }
            var reader = readers.next();
            reader.setInput(iis);
            long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
            if (pixels > MAX_PIXELS) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "IMAGE_INVALID", "Image trop grande.");
            }
            BufferedImage source = reader.read(0);
            reader.dispose();
            if (source == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "IMAGE_INVALID", "Le fichier n'est pas une image valide.");
            }
            BufferedImage image = resize(source);
            float quality = 0.85f;
            byte[] out = encode(image, quality);
            while (out.length > MAX_OUTPUT_BYTES && quality > 0.4f) {
                quality -= 0.1f;
                out = encode(image, quality);
            }
            if (out.length > MAX_OUTPUT_BYTES) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "IMAGE_TOO_LARGE", "Image trop volumineuse après compression.");
            }
            return out;
        } catch (IOException | RuntimeException e) {
            if (e instanceof ApiException api) {
                throw api;
            }
            throw new ApiException(HttpStatus.BAD_REQUEST, "IMAGE_INVALID", "Le fichier n'est pas une image valide.");
        }
    }

    private static BufferedImage resize(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        double scale = Math.min(1.0, (double) MAX_SIDE / Math.max(w, h));
        int nw = Math.max(1, (int) Math.round(w * scale));
        int nh = Math.max(1, (int) Math.round(h * scale));
        BufferedImage rgb = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setColor(java.awt.Color.WHITE);
        g.fillRect(0, 0, nw, nh);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, nw, nh, null);
        g.dispose();
        return rgb;
    }

    private static byte[] encode(BufferedImage image, float quality) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(quality);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (MemoryCacheImageOutputStream out = new MemoryCacheImageOutputStream(bos)) {
            writer.setOutput(out);
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
        return bos.toByteArray();
    }
}
