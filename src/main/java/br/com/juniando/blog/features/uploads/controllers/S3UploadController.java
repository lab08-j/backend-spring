package br.com.juniando.blog.features.uploads.controllers;

import br.com.juniando.blog.features.uploads.dtos.AwsS3ResponseDto;
import br.com.juniando.blog.features.uploads.dtos.ImageUploadDto;
import br.com.juniando.blog.features.uploads.models.ImageUpload;
import br.com.juniando.blog.features.uploads.services.S3Service;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/upload")
@Tag(name = "Image Upload", description = "Upload of images JPEG, PNG and WEBP to service AWS S3")
public class S3UploadController {

    @Autowired
    private S3Service s3Service;

    @Operation(summary = "Make upload of images", description = "Received images in MultipartFile type" +
            " and return ID and URL from images. Can be send 5 files per request and 2MB of limit per file.")
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "File save in AWS S3 service and URL save in" +
                    " database, url returned.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ImageUploadDto.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                                    "id": 1,
                                                    "urlFile": "https://bucket-juniando.s3.amazonaws.com/41a47519-a7c8-4b6b-8119-58bf0cfe5c74-images.jpg"
                                            }
                                            """
                            )
                    )

            ),
            @ApiResponse(responseCode = "400",
                    description = "Upload failed. The files reproved in validation.",
                    content = @Content(
                            mediaType = "application/json",
                            examples = {
                                    @ExampleObject(
                                            summary = "Files limit exceeded",
                                            name = "Just can 5 files per request"
                                    ),
                                    @ExampleObject(
                                            summary = "Invalid type",
                                            name = "Just JPEG, PNG and WEBP files"
                                    ),
                                    @ExampleObject(
                                            summary = "No files",
                                            name = "Necessary send between 1 and 5 files from type images"
                                    )
                            }
                    )
            ),
            @ApiResponse(responseCode = "413",
                    description = "Request entity too large.",
                    content = @Content(
                            mediaType = "application/json"
                    )
            )
    })
    @PostMapping
    public ResponseEntity<?> upload (@Parameter(description = "Images from type List<MultipartFile>",
            example = "Images with 'key: file' and types JPEG, PNG and WEBP")
                                         @RequestParam(value = "file", required = false) List<MultipartFile> fileList){

        if (fileList == null || fileList.isEmpty() || fileList.stream().allMatch(MultipartFile::isEmpty)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("No file uploaded.");
        }

        try {
            List<AwsS3ResponseDto> fileResponseList = new ArrayList<AwsS3ResponseDto>();
            List<ImageUpload> imageUploadList = s3Service.uploadFiles(fileList);
            for (ImageUpload imageUpload : imageUploadList) {
                fileResponseList.add(new AwsS3ResponseDto(imageUpload.getId(), imageUpload.getUrlFile()));
            }

            return ResponseEntity.status(HttpStatus.OK).body(fileResponseList);

        } catch (IOException e){
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(e.getMessage());
        } catch (IllegalArgumentException e){
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        } catch (MultipartException e) {
            return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE).body(e.getMessage());
        }

    }

}
