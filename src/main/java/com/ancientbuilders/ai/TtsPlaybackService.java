package com.ancientbuilders.ai;

import com.ancientbuilders.config.AncientBuildersConfig;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Optional offline OS-voice playback. It never blocks the Minecraft server thread. */
public final class TtsPlaybackService {
    private static final ExecutorService VOICE_QUEUE = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "ancient-builders-tts");
        thread.setDaemon(true);
        return thread;
    });

    private TtsPlaybackService() {}

    public static void speak(String text) {
        if (!AncientBuildersConfig.TTS_ENABLED.get()
                || !("system".equalsIgnoreCase(AncientBuildersConfig.TTS_PROVIDER.get())
                || "local".equalsIgnoreCase(AncientBuildersConfig.TTS_PROVIDER.get()))
                || text == null || text.isBlank()) return;
        String safeText = text.replaceAll("[\\r\\n\\t]+", " ").strip();
        if (safeText.isEmpty()) return;
        safeText = safeText.substring(0, Math.min(500, safeText.length()));
        final String toSpeak = safeText;
        VOICE_QUEUE.execute(() -> generateAndPlay(toSpeak));
    }

    private static void generateAndPlay(String text) {
        Path audio = null;
        try {
            String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            boolean windows = os.contains("win");
            boolean mac = os.contains("mac");
            audio = Files.createTempFile("ancient-builders-voice-", windows ? ".wav" : mac ? ".aiff" : ".wav");
            String voice = configuredVoice();
            ProcessBuilder process;
            if (windows) {
                process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command",
                        "$ErrorActionPreference='Stop'; Add-Type -AssemblyName System.Speech; "
                                + "$s=New-Object System.Speech.Synthesis.SpeechSynthesizer; "
                                + "$s.SetOutputToWaveFile($env:AB_TTS_FILE); "
                                + "if ($env:AB_TTS_VOICE -and $env:AB_TTS_VOICE -ne 'default') { $s.SelectVoice($env:AB_TTS_VOICE) }; "
                                + "$s.Speak($env:AB_TTS_TEXT); $s.Dispose();");
                process.environment().put("AB_TTS_FILE", audio.toAbsolutePath().toString());
                process.environment().put("AB_TTS_VOICE", voice);
                process.environment().put("AB_TTS_TEXT", text);
            } else if (mac) {
                if (voice.equalsIgnoreCase("default")) {
                    process = new ProcessBuilder("say", "-o", audio.toAbsolutePath().toString(), text);
                } else {
                    process = new ProcessBuilder("say", "-v", voice, "-o", audio.toAbsolutePath().toString(), text);
                }
            } else {
                String executable = System.getenv().getOrDefault("ANCIENT_BUILDERS_ESPEAK", "espeak-ng");
                if (voice.equalsIgnoreCase("default")) {
                    process = new ProcessBuilder(executable, "--stdout", text);
                } else {
                    process = new ProcessBuilder(executable, "--stdout", "-v", voice, text);
                }
                process.redirectOutput(audio.toFile());
            }
            process.redirectError(ProcessBuilder.Redirect.DISCARD);
            Process child = process.start();
            boolean finished = child.waitFor(20, TimeUnit.SECONDS);
            if (!finished) {
                child.destroyForcibly();
                return;
            }
            if (child.exitValue() != 0 || Files.size(audio) < 128) return;
            playClip(audio);
        } catch (Exception ignored) {
            // Offline voice is optional; a missing OS voice/TTS executable must not affect the game.
        } finally {
            if (audio != null) {
                try { Files.deleteIfExists(audio); } catch (IOException ignored) { }
            }
        }
    }

    private static void playClip(Path file) throws Exception {
        try (AudioInputStream input = AudioSystem.getAudioInputStream(file.toFile())) {
            Clip clip = AudioSystem.getClip();
            clip.open(input);
            try {
                clip.start();
                while (clip.isRunning()) Thread.sleep(80L);
            } finally {
                clip.stop();
                clip.close();
            }
        }
    }

    private static String configuredVoice() {
        String environment = System.getenv("ANCIENT_BUILDERS_TTS_VOICE");
        if (environment != null && !environment.isBlank()) return environment.strip();
        String configured = AncientBuildersConfig.TTS_VOICE.get();
        return configured == null || configured.isBlank() ? "default" : configured.strip();
    }
}
