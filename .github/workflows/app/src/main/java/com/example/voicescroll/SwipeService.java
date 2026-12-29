package com.example.voicescroll;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Path;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityEvent;

import java.util.ArrayList;

public class SwipeService extends AccessibilityService {

    private SpeechRecognizer speechRecognizer;
    private Intent recognizerIntent;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean isListening = false;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        initSpeechRecognizer();
        startListening();
    }

    private void initSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            return;
        }
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizerIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU");
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);

        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {}

            @Override
            public void onBeginningOfSpeech() {}

            @Override
            public void onRmsChanged(float rmsdB) {}

            @Override
            public void onBufferReceived(byte[] buffer) {}

            @Override
            public void onEndOfSpeech() {}

            @Override
            public void onError(int error) {
                isListening = false;
                restartListening(500);
            }

            @Override
            public void onResults(Bundle results) {
                handleResults(results);
                isListening = false;
                restartListening(300);
            }

            @Override
            public void onPartialResults(Bundle partialResults) {
                handleResults(partialResults);
            }

            @Override
            public void onEvent(int eventType, Bundle params) {}
        });
    }

    private void handleResults(Bundle bundle) {
        ArrayList<String> matches = bundle.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (matches == null || matches.isEmpty()) return;

        for (String text : matches) {
            String cmd = text.toLowerCase();
            if (cmd.contains("дальше") || cmd.contains("вниз") || cmd.contains("следующ") || cmd.contains("next") || cmd.contains("down")) {
                performSwipe(true);
                return;
            } else if (cmd.contains("назад") || cmd.contains("вверх") || cmd.contains("предыдущ") || cmd.contains("back") || cmd.contains("up")) {
                performSwipe(false);
                return;
            }
        }
    }

    private void performSwipe(boolean swipeUpForNext) {
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        int width = metrics.widthPixels;
        int height = metrics.heightPixels;

        float startX = width / 2f;
        float startY = swipeUpForNext ? height * 0.8f : height * 0.25f;
        float endY = swipeUpForNext ? height * 0.2f : height * 0.8f;

        Path path = new Path();
        path.moveTo(startX, startY);
        path.lineTo(startX, endY);

        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(new GestureDescription.StrokeDescription(path, 0, 300));
        dispatchGesture(builder.build(), null, null);
    }

    private void startListening() {
        if (speechRecognizer != null && !isListening) {
            isListening = true;
            try {
                speechRecognizer.startListening(recognizerIntent);
            } catch (Exception e) {
                isListening = false;
                restartListening(1000);
            }
        }
    }

    private void restartListening(long delayMs) {
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(this::startListening, delayMs);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
    }
}
