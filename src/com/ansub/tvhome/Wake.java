package com.ansub.tvhome;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;

// Listens for the word "tv" while the home screen is in front and then opens the conversation.
// It stops the moment the home screen is hidden, so it never listens to what is playing.
final class Wake implements RecognitionListener {
    interface Heard { void onWake(); }

    private static final long RETRY_MS = 1500, BACKOFF_MS = 10000;
    private static final int BACKOFF_AFTER = 5;
    // Each listening turn is held open for a while, so the TV's microphone light blinks once every
    // few seconds instead of once a second.
    private static final int TURN_MS = 8000;

    private final Activity activity;
    private final Heard heard;
    private final Handler main = new Handler(android.os.Looper.getMainLooper());
    private SpeechRecognizer recognizer;
    private boolean running, busy;
    private int misses;

    Wake(Activity activity, Heard heard) {
        this.activity = activity;
        this.heard = heard;
    }

    void start() {
        if (running) return;
        if (!SpeechRecognizer.isRecognitionAvailable(activity)) {
            android.util.Log.i("tvhome", "no speech recognizer on this TV: voice wake is off");
            return;
        }
        running = true;
        misses = 0;
        listen();
    }

    void stop() {
        running = false;
        busy = false; // a cancelled recogniser never calls back, so nothing else would clear this
        main.removeCallbacksAndMessages(null);
        if (recognizer != null) { recognizer.cancel(); recognizer.destroy(); recognizer = null; }
    }

    private void listen() {
        if (!running || busy) return;
        if (!SpeechRecognizer.isRecognitionAvailable(activity)) { running = false; return; }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(activity);
            recognizer.setRecognitionListener(this);
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, (long) TURN_MS);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, (long) TURN_MS);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L);
        busy = true;
        try { recognizer.startListening(i); }
        catch (Exception e) {
            busy = false;
            running = false;
            android.util.Log.w("tvhome", "wake stopped: " + e);
        }
    }

    private void again(long delay) {
        busy = false;
        if (!running) return;
        main.postDelayed(this::listen, delay);
    }

    // "TV", "T V", "hey TV" all count; the rest of the sentence is ignored.
    private boolean isWake(String said) {
        String s = said.toLowerCase(java.util.Locale.US).replaceAll("[^a-z ]", " ").trim();
        String[] words = s.split("\\s+");
        for (int i = 0; i < words.length; i++) {
            if (words[i].equals("tv")) return true;
            if (words[i].equals("t") && i + 1 < words.length && words[i + 1].equals("v")) return true;
        }
        return false;
    }

    @Override public void onReadyForSpeech(Bundle p) {}
    @Override public void onBeginningOfSpeech() {}
    @Override public void onRmsChanged(float rms) {}
    @Override public void onBufferReceived(byte[] b) {}
    @Override public void onEndOfSpeech() {}

    @Override public void onError(int error) {
        misses++;
        if (misses == 1 || misses == BACKOFF_AFTER) android.util.Log.i("tvhome", "wake error " + error);
        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
                || error == SpeechRecognizer.ERROR_CLIENT) { running = false; busy = false; return; }
        again(misses >= BACKOFF_AFTER ? BACKOFF_MS : RETRY_MS);
    }

    @Override public void onResults(Bundle results) {
        if (!running) { busy = false; return; } // a late result after stop() must not open a screen
        misses = 0;
        busy = false;
        ArrayList<String> found = results == null ? null : results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (found != null) {
            for (String s : found) {
                if (isWake(s)) {
                    running = false;
                    heard.onWake();
                    return;
                }
            }
        }
        again(RETRY_MS);
    }

    @Override public void onPartialResults(Bundle partial) {
        if (!running) return; // a late partial after Home must not open Ask over another app
        ArrayList<String> found = partial == null ? null : partial.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (found == null) return;
        for (String s : found) {
            if (isWake(s)) {
                // Cut the microphone now: the rest of the sentence belongs to the conversation screen.
                if (recognizer != null) recognizer.cancel();
                running = false;
                busy = false;
                heard.onWake();
                return;
            }
        }
    }

    @Override public void onEvent(int type, Bundle params) {}
}
