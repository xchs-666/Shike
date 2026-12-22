package com.shike.recognition;

import java.util.List;

public interface DishRecognitionClient {

    List<RecognitionCandidate> analyze(byte[] image, int topNum);

    /**
     * 是否为演示用的 mock 实现。前端据此提示用户当前结果并非真实 AI 识别。
     */
    default boolean isMock() {
        return false;
    }
}
