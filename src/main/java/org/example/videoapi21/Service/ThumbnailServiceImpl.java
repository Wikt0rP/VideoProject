package org.example.videoapi21.Service;

import org.example.videoapi21.Exception.CouldNotSaveFileException;
import org.example.videoapi21.Exception.InvalidImageFormatException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.UUID;

@Service
public class ThumbnailServiceImpl implements ThumbnailService{
    private static final String thumbnailPath = "thumbnails/";


    @Override
    public String saveThumbnail(MultipartFile file) throws InvalidImageFormatException, IOException {
        BufferedImage image = getBuggeredImage(file);
        image = removeTransparency(image);
        return saveAsJpg(image);
    }

    private BufferedImage getBuggeredImage(MultipartFile file) throws InvalidImageFormatException, IOException{
        BufferedImage image = ImageIO.read(file.getInputStream());
        if(image == null){
            throw new InvalidImageFormatException("Image file is null");
        }
        return image;
    }

    private  BufferedImage removeTransparency(BufferedImage image) {
        BufferedImage rgbImage = new BufferedImage(
                image.getWidth(),
                image.getHeight(),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgbImage.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());

        g.drawImage(image, 0, 0, null);
        g.dispose();
        return rgbImage;
    }

    private  String saveAsJpg(BufferedImage image) throws IOException {
        File dir = new File(thumbnailPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        String filename = UUID.randomUUID() + ".jpg";
        File outputFile = new File(thumbnailPath + filename);
        ImageIO.write(image, "jpg", outputFile);

        return outputFile.getAbsolutePath();
    }
}
