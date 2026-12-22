package com.shike.recognition;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@Profile("dev")
public class MockRecognitionClient implements DishRecognitionClient {

    private static final List<RecognitionCandidate> CANDIDATES = List.of(
            new RecognitionCandidate("口水鸡", new BigDecimal("0.87"), new BigDecimal("160"), null, null, null),
            new RecognitionCandidate("钵钵鸡", new BigDecimal("0.06"), new BigDecimal("173"), null, null, null),
            new RecognitionCandidate("夫妻肺片", new BigDecimal("0.02"), new BigDecimal("152"), null, null, null)
    );

    @Override
    public List<RecognitionCandidate> analyze(byte[] image, int topNum) {
        int limit = Math.max(0, Math.min(topNum, CANDIDATES.size()));
        return CANDIDATES.subList(0, limit);
    }
}
