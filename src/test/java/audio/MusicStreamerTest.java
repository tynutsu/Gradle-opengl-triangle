package audio;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: music streaming (Chapter 05 §5.6, §5.10). OGG
 * is decoded in 4096-frame chunks, double-buffered; a looping
 * stream seeks sample-accurately to its loop start and never
 * finishes, a non-looping stream finishes once the last chunk
 * has played. The null backend stands in for a device: it
 * reports every queued buffer as played on unqueue, so the
 * streamer advances as fast as update() is called.
 */
@Tag("unit")
public class MusicStreamerTest {

    private static final java.nio.file.Path HUM =
            Paths.get("assets", "audio", "ambient", "lantern-hum.ogg");

    @Test
    void streamsInChunksDoubleBuffered() throws Exception {
        NullAudioBackend backend = new NullAudioBackend();
        backend.open(null);
        MusicStreamer streamer = new MusicStreamer(backend, HUM,
                "audio/ambient/lantern-hum.ogg", 0f, 0f, false, backend.createSource());
        streamer.start();
        assertEquals(2, backend.buffersQueued(streamer.sourceHandle()));
        assertTrue(backend.isPlaying(streamer.sourceHandle()));
        assertFalse(streamer.finished());
        streamer.close();
    }

    @Test
    void nonLoopingStreamFinishes() throws Exception {
        NullAudioBackend backend = new NullAudioBackend();
        backend.open(null);
        MusicStreamer streamer = new MusicStreamer(backend, HUM,
                "audio/ambient/lantern-hum.ogg", 0f, 0f, false, backend.createSource());
        streamer.start();
        for (int i = 0; i < 40 && !streamer.finished(); i++) {
            streamer.update();
        }
        assertTrue(streamer.finished());
        streamer.close();
    }

    @Test
    void loopingStreamNeverFinishes() throws Exception {
        NullAudioBackend backend = new NullAudioBackend();
        backend.open(null);
        MusicStreamer streamer = new MusicStreamer(backend, HUM,
                "audio/ambient/lantern-hum.ogg", 0f, 0f, true, backend.createSource());
        streamer.start();
        for (int i = 0; i < 60; i++) {
            streamer.update();
            assertFalse(streamer.finished());
        }
        streamer.close();
    }

    @Test
    void loopSeekIsSampleAccurate() throws Exception {
        // Decode the whole clip, then seek to a frame and read:
        // the samples after the seek must be exactly the samples
        // at that offset in the full decode — a seek that lands
        // even one sample off would click at the loop point.
        // (The decoder's reported offset can run up to a block
        // ahead of the read position after a seek — what matters
        // is the samples the read returns, and those are exact.)
        OggDecoder.DecodedOgg full = OggDecoder.decode(HUM);
        try (OggDecoder.OggStream stream = OggDecoder.open(HUM)) {
            int seekTo = 22050; // 0.5 s in
            stream.seekFrames(seekTo);
            short[] chunk = stream.readFrames(1024);
            assertEquals(1024, chunk.length / Math.max(1, stream.channels()));
            for (int i = 0; i < chunk.length; i++) {
                assertEquals(full.pcm()[seekTo * stream.channels() + i], chunk[i],
                        "sample " + i + " after seeking to frame " + seekTo);
            }
        }
    }

    @Test
    void loopJoinDoesNotClick() throws Exception {
        // The hum is a whole number of cycles in its 2 s, so the
        // last sample joins the first with no step — the loop
        // point is continuous at the sample level. OGG is lossy,
        // so the tolerance is small but not zero.
        OggDecoder.DecodedOgg decoded = OggDecoder.decode(HUM);
        short[] pcm = decoded.pcm();
        int jump = Math.abs(pcm[pcm.length - 1] - pcm[0]);
        assertTrue(jump < 1500, "loop join jumps by " + jump + " (of 32767)");
    }

    @Test
    void corruptOggFailsToOpen(@org.junit.jupiter.api.io.TempDir java.nio.file.Path temp) throws Exception {
        java.nio.file.Path bad = temp.resolve("bad.ogg");
        java.nio.file.Files.write(bad, "not an ogg file".getBytes());
        NullAudioBackend backend = new NullAudioBackend();
        backend.open(null);
        org.junit.jupiter.api.Assertions.assertThrows(AudioLoadException.class,
                () -> new MusicStreamer(backend, bad, "bad.ogg", 0f, 0f, false,
                        backend.createSource()));
    }
}
