package com.shike.recognition;

import com.shike.auth.security.AuthPrincipal;
import com.shike.common.api.ApiResponse;
import com.shike.recognition.dto.RecognitionData;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/recognition")
@RequiredArgsConstructor
@Validated
public class RecognitionController {

    private final RecognitionService recognitionService;

    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<RecognitionData> analyze(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestPart("image") MultipartFile image,
            @RequestParam(defaultValue = "5") @Min(1) @Max(5) int topNum
    ) {
        return ApiResponse.ok(recognitionService.analyze(principal.userId(), image, topNum));
    }
}
