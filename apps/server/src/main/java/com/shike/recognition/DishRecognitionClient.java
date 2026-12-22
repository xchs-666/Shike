package com.shike.recognition;

import java.util.List;

public interface DishRecognitionClient {

    List<RecognitionCandidate> analyze(byte[] image, int topNum);
}
