package com.ansub.tvhome;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Locale;

// Say something, hear an answer, then say the next thing. Back leaves.
public class Ask extends Activity implements RecognitionListener {
    static final String PREFS = "config", KEY = "openai_key";
    static final String BASE = "ai_base", MODEL = "ai_model";
    // Read by the home screen too: it is what makes the TV answer to "tv" without anyone pressing a key.
    static final String WAKE = "wake";
    private static final int KEEP_TURNS = 8; // older turns are dropped so the request stays small
    private static final String UTTERANCE = "answer";

    private final Handler main = new Handler(Looper.getMainLooper());
    private float scale = 1f;
    private TextView title, said, replyText;
    private SpeechRecognizer recognizer;
    private TextToSpeech tts;
    private boolean ttsReady, listening, answered, thinking, paused;
    private int misses; // consecutive recogniser errors; stops the loop instead of retrying forever
    private int askSeq; // a newer question makes an older answer stale, so it is dropped instead of shown
    private final JSONArray turns = new JSONArray();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        scale = getResources().getDisplayMetrics().widthPixels / 1920f;
        getWindow().setBackgroundDrawable(new ColorDrawable(0xFF050405));
        setContentView(buildScreen());
        startVoice();
    }

    private int px(int v) {
        return Math.round(v * scale);
    }

    private TextView text(int size, int color, android.graphics.Typeface tf) {
        TextView t = new TextView(this);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size);
        t.setTextColor(color);
        if (tf != null) t.setTypeface(tf);
        return t;
    }

    private LinearLayout buildScreen() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(px(160), 0, px(160), 0);

        title = text(px(34), 0xA8FFFFFF, MainActivity.regular);
        said = text(px(40), 0x99FFFFFF, MainActivity.regular);
        said.setMaxLines(4);
        said.setEllipsize(android.text.TextUtils.TruncateAt.END);
        replyText = text(px(52), Color.WHITE, MainActivity.semibold);
        replyText.setLineSpacing(px(10), 1f);
        replyText.setMaxLines(12);
        replyText.setEllipsize(android.text.TextUtils.TruncateAt.END);
        // Reading it aloud for TalkBack is the same job the screen does for eyes.
        title.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        replyText.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);

        box.addView(title);
        box.addView(said, gap(28));
        box.addView(replyText, gap(20));
        return box;
    }

    private void startVoice() {
        tts = new TextToSpeech(this, status -> {
            // Back can close this screen before the voice engine is up, and onDestroy then drops it.
            ttsReady = status == TextToSpeech.SUCCESS && tts != null;
            if (ttsReady) {
                int lang = tts.setLanguage(Locale.US);
                ttsReady = lang != TextToSpeech.LANG_MISSING_DATA && lang != TextToSpeech.LANG_NOT_SUPPORTED;
            }
            if (!ttsReady) {
                if (answered) listen(); // no voice on this TV: still let the next question through
                return;
            }
            final Runnable next = () -> main.post(() -> { if (answered) listen(); });
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) {}
                @Override public void onDone(String id) { next.run(); }
                @Override public void onError(String id) {
                    android.util.Log.w("tvhome", "voice stopped mid-answer: " + id);
                    next.run();
                }
            });
        });
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(this);
        say("Say anything");
        listen();
    }

    private LinearLayout.LayoutParams gap(int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = px(top);
        return lp;
    }

    private void say(String s) {
        title.setText(s);
        title.setVisibility(s.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private String key() {
        return getSharedPreferences(PREFS, 0).getString(KEY, null);
    }

    private void listen() {
        if (paused || isFinishing()) return; // an answer landing after Back must not open the mic
        if (listening) return; // a queued re-listen must not start the recogniser a second time
        // An answer already on its way owns the screen: opening the mic now would make that answer
        // stale and drop it, after it was paid for.
        if (thinking) return;
        if (key() == null) {
            say("Ask a grown-up to add the key");
            said.setText("They set it up on a laptop, then come back here.");
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            say("I can't hear you");
            said.setText("This TV's voice app is missing or switched off.");
            return;
        }
        listening = true;
        answered = false;
        askSeq++; // a fresh listen makes an answer still in flight stale, so it is dropped not spoken
        say("Listening…");
        said.setText(""); // the last question or the last error must not sit under a fresh listen
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        try { recognizer.startListening(i); } catch (Exception e) {
            listening = false;
            android.util.Log.w("tvhome", "mic would not start: " + e);
            said.setText("Press OK to try again.");
            say("I can't hear you");
        }
    }

    private void ask(String question) {
        if (question.trim().isEmpty()) { listen(); return; }
        listening = false;
        answered = true;
        thinking = true;
        said.setText(question);
        say("Thinking…");
        // The question joins the real history only once an answer arrives, so a failed request
        // cannot leave a question with no reply behind and make the next call send two in a row.
        final JSONArray asked = copyOf(turns);
        asked.put(quietPut("user", question));
        trim(asked);

        final String k = key();
        final int seq = ++askSeq;
        SharedPreferences p = getSharedPreferences(PREFS, 0);
        final String base = p.getString(BASE, Chat.BASE);
        final String model = p.getString(MODEL, Chat.MODEL);
        new Thread(() -> {
            String answer = null;
            int refused = 0;
            try { answer = Chat.reply(k, base, model, asked); }
            catch (Chat.Refused r) { refused = r.code; android.util.Log.w("tvhome", "ask refused: " + r.code); }
            catch (Exception e) { android.util.Log.w("tvhome", "ask failed", e); }
            final String a = answer;
            final int r = refused;
            main.post(() -> {
                if (isFinishing() || isDestroyed() || paused) return;
                if (seq != askSeq) return; // a later question is already out or on screen
                thinking = false;
                if (a == null) {
                    sayFailed(r);
                    return;
                }
                turns.put(quietPut("user", question));
                turns.put(quietPut("assistant", a));
                trim(turns);
                showAnswer(a);
                say("");
                speak(a);
            });
        }).start();
    }

    // A long answer shrinks instead of losing its tail to an ellipsis: the screen must show what
    // the speaker is reading out.
    private void showAnswer(String a) {
        boolean longText = a.length() > 300;
        replyText.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px(longText ? 38 : 52));
        replyText.setMaxLines(longText ? 13 : 8);
        replyText.setText(a);
    }

    // A refused key or an empty balance never fixes itself by asking again, so name who can fix it.
    private void sayFailed(int refused) {
        answered = false; // keep the microphone shut: the message must stay on screen
        if (refused == 401 || refused == 403) {
            say("The key didn't work");
            said.setText("Ask a grown-up to check the key.");
            speak("A grown-up needs to check the key.");
        } else if (refused == 402) {
            say("The service said no");
            said.setText("It may need credit. Ask a grown-up.");
            speak("A grown-up needs to check the account.");
        } else if (refused == 429) {
            say("Too many questions at once");
            said.setText("Press OK in a minute.");
            speak("Too many questions. Try again in a minute.");
        } else {
            say("I couldn't get an answer");
            said.setText("Press OK to try again.");
            speak("Press OK to try again.");
        }
    }

    // Snapshot for the worker thread: the live list keeps changing while the request is out.
    private static JSONArray copyOf(JSONArray turns) {
        try { return new JSONArray(turns.toString()); }
        catch (Exception e) { android.util.Log.w("tvhome", "could not copy history", e); return new JSONArray(); }
    }

    // Dropped in pairs: a history that starts with an answer reads as a provider request with no
    // question in front of it, which some of them refuse.
    private static void trim(JSONArray list) {
        while (list.length() > KEEP_TURNS * 2) {
            list.remove(0);
            if (list.length() > 0) list.remove(0);
        }
    }

    private static JSONObject quietPut(String role, String content) {
        try { return new JSONObject().put("role", role).put("content", content); }
        catch (Exception e) { return new JSONObject(); }
    }

    private void speak(String text) {
        // A call that fails outright fires no callback, so the microphone would never reopen.
        boolean started = ttsReady && tts != null
                && tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE) == TextToSpeech.SUCCESS;
        if (!started && answered) main.postDelayed(this::listen, 1500);
    }

    @Override
    protected void onPause() {
        super.onPause();
        paused = true;
        boolean wasListening = listening;
        listening = false; // the recogniser is cancelled below, so the screen must stop saying it listens
        thinking = false; // a dropped answer must not leave the OK key ignored for good
        askSeq++; // an answer still out when the screen is left must not be spoken on the way back
        // The title would otherwise still read "Listening…" with the microphone shut when the screen
        // comes back, and onResume only repairs that when an answer is already on screen.
        if (wasListening) say("Press OK to ask again");
        main.removeCallbacksAndMessages(null); // a queued listen() must not wake the mic in the background
        if (recognizer != null) recognizer.cancel();
        if (tts != null) tts.stop();
    }

    @Override
    protected void onResume() {
        super.onResume();
        paused = false;
        // An answer that landed while the screen was away is dropped, so leave a way back in.
        if (!listening && !thinking && answered) {
            say("Press OK to ask again");
            said.setText("");
        }
    }

    @Override
    protected void onDestroy() {
        main.removeCallbacksAndMessages(null);
        listening = false;
        thinking = false;
        ttsReady = false;
        if (recognizer != null) { recognizer.destroy(); recognizer = null; }
        if (tts != null) { tts.shutdown(); tts = null; }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() { finish(); }

    // OK starts a new question whenever the TV is not already listening, so a stuck state
    // ("I can't hear anyone", a failed answer) always has a way back without leaving the screen.
    @Override
    public boolean onKeyDown(int code, android.view.KeyEvent ev) {
        if ((code == android.view.KeyEvent.KEYCODE_DPAD_CENTER || code == android.view.KeyEvent.KEYCODE_ENTER
                || code == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER) && !listening && !thinking) {
            if (answered && ttsReady) tts.stop();
            misses = 0; // pressing OK is a fresh start, not a continuation of the failed run
            listen();
            return true;
        }
        return super.onKeyDown(code, ev);
    }

    @Override public void onReadyForSpeech(Bundle p) {}
    @Override public void onBeginningOfSpeech() {}
    @Override public void onRmsChanged(float rms) {}
    @Override public void onBufferReceived(byte[] b) {}
    @Override public void onEndOfSpeech() { if (listening) say("One moment…"); }
    @Override public void onError(int error) {
        listening = false;
        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
            say("The TV won't let the mic listen");
            said.setText("Turn the microphone on for this app in Settings, then press OK.");
            return;
        }
        // A dead network is not a mumbling child, so it must not count as a miss and tell them to
        // say it again.
        if (error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
                || error == SpeechRecognizer.ERROR_SERVER) {
            say("The TV needs the internet");
            said.setText("Check the connection, then press OK.");
            return;
        }
        missed();
    }
    @Override public void onResults(Bundle results) {
        listening = false;
        ArrayList<String> found = results == null ? null : results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (found == null || found.isEmpty() || found.get(0).trim().isEmpty()) {
            missed(); // an empty result is as much a miss as an error, or a deaf microphone spins
            return;
        }
        misses = 0;
        ask(found.get(0));
    }

    // A permanent error (no mic, no service) would otherwise loop for ever, so stop after three.
    private void missed() {
        if (++misses >= 3) {
            say("I can't hear you");
            said.setText("Press OK to try again.");
            return;
        }
        say("I didn't catch that. Say it again.");
        main.postDelayed(this::listen, 900);
    }
    // Only while the microphone is open: a partial that arrives after it closed would overwrite the
    // question with half a sentence after the answer is already on screen.
    @Override public void onPartialResults(Bundle partial) {
        ArrayList<String> found = partial == null ? null : partial.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (listening && found != null && !found.isEmpty()) said.setText(found.get(0));
    }
    @Override public void onEvent(int type, Bundle params) {}
}
