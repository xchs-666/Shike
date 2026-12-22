package com.shike.recognition.dto;

import java.util.List;

public record RecognitionData(
        String recognitionId,
        boolean cached,
        boolean fallback,
        String fallbackReason,
        List<RecognitionCandidateView> candidates,
        boolean demo
) {
}
