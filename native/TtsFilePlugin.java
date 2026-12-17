package com.freevideo.studio;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Base64;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.util.Locale;
import java.util.UUID;

/** Turns text into a WAV file with the phone's own free text-to-speech engine. */
@CapacitorPlugin(name = "TtsFile")
public class TtsFilePlugin extends Plugin {
  private TextToSpeech tts;
  private boolean ready = false;

  private void ensure(final Runnable ok, final PluginCall call) {
    if (ready) { ok.run(); return; }
    tts = new TextToSpeech(getContext(), status -> {
      if (status == TextToSpeech.SUCCESS) { ready = true; ok.run(); }
      else call.reject("Speech engine not configured. Install Speech Services by Google in Android settings.");
    });
  }

  @PluginMethod
  public void synth(final PluginCall call) {
    final String text = call.getString("text", "");
    final String lang = call.getString("lang", "en-US");
    ensure(() -> {
      tts.setLanguage(Locale.forLanguageTag(lang));
      final String id = UUID.randomUUID().toString();
      final File f = new File(getContext().getCacheDir(), id + ".wav");
      tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
        @Override public void onStart(String u) {}
        @Override public void onDone(String u) {
          try {
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close(); f.delete();
            JSObject r = new JSObject();
            r.put("wav", Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP));
            call.resolve(r);
          } catch (Exception e) { call.reject(String.valueOf(e.getMessage())); }
        }
        @Override public void onError(String u) { call.reject("Speech failed"); }
      });
      if (tts.synthesizeToFile(text, null, f, id) != TextToSpeech.SUCCESS) call.reject("Speech failed");
    }, call);
  }
}
