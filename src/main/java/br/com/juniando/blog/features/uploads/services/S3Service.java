package br.com.juniando.blog.features.uploads.services;

import br.com.juniando.blog.features.uploads.models.ImageUpload;
import br.com.juniando.blog.features.uploads.repositories.ImageUploadRepository;
import br.com.juniando.blog.features.uploads.validations.FileValidation;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.awt.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class S3Service {

    private final S3Client s3Client;
    private final String bucketName;
    private final ImageUploadRepository imageUploadRepository;

    public S3Service (S3Client s3Client, @Value("${aws.s3.bucket-name}") String bucketName, ImageUploadRepository imageUploadRepository){
        this.bucketName = bucketName;
        this.s3Client = s3Client;
        this.imageUploadRepository = imageUploadRepository;
    }

    /**
     * Save images in storage service
     * @param files List of MultipartFile containing images.
     * @return List of ImageUpload containing url these images.
     * @throws IOException if corrupted files or block process.
     * @throws IllegalArgumentException if files not images format.
     * @throws MultipartException if files empty.
     */
    public List<ImageUpload> uploadFiles (List<MultipartFile> files) throws IOException, IllegalArgumentException, MultipartException {

        if (files.isEmpty()) {
            throw new MultipartException("No file uploaded");
        }

        validateSizeFile(files);
        validateSizeRequest(files);

        List<ImageUpload> imageUploadList = new ArrayList<>();
        for (MultipartFile fileTemp : files){
            imageUploadList.add(uploadFile(fileTemp));
        }

        return imageUploadList;
    }

    /**
    * Make the upload of images PNG, JPEG and WEBP.
    * @param file - One image
    * @return Receive the return of the saveUrlImage send String containing url generated.
    * @throws IOException if file no exist.
    * @throws IllegalArgumentException if the file not compatible with types authorized.
    * */
    public ImageUpload uploadFile(MultipartFile file) throws IOException, IllegalArgumentException {

        if (!FileValidation.isValidFileType(file)) {
            throw new IllegalArgumentException("File format invalid.");
        }

        String key = UUID.randomUUID()+"-"+file.getOriginalFilename();

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(file.getContentType())
                .build();
        s3Client.putObject(putObjectRequest, RequestBody.fromBytes(file.getBytes()));

        String urlImage = "https://" + bucketName + ".s3.amazonaws.com/" + key;

        return saveUrlImage(urlImage);
    }

    /**
     * Save an url in database
     * @param imageUrl String url to access the image.
     * @return Receive the return value from the save method of the JPA repository.
     */
    public ImageUpload saveUrlImage (String imageUrl){

        return imageUploadRepository.save(new ImageUpload(imageUrl));

    }

    /**
     * File size limit validate
     * @param fileList List of images of the MultiparFile type
     * @return boolean false if limit per file not exceeded.
     * @throws IllegalArgumentException if limit per file exceeded.
     */
    public boolean validateSizeFile (List<MultipartFile> fileList) throws IllegalArgumentException {
        //2mb size limit per file
        long sizeLimit = 2 * 1024 * 1024;
        for (MultipartFile fileTemp : fileList) {
            if (fileTemp.getSize() > sizeLimit){
                throw new IllegalArgumentException("Upload Failed, the file size exceeds the limit. Only 2 MB per image.");
            }
        }
        return false;
    }

    /**
     * Request size limit validate
     * @param fileList List of images of the MultiparFile type
     * @return boolean false if quantity limit of the request not exceeded.
     * @throws IllegalArgumentException if quantity limit of the request exceeded.
     */
    public boolean validateSizeRequest (List<MultipartFile> fileList) throws IllegalArgumentException {
        //5 files limit per request
        int filesLimit = 5;
        if (fileList.size() > filesLimit) {
            throw new IllegalArgumentException("Upload Failed, only 5 files per request.");
        }
        return false;
    }
}
