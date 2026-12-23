package androidx.media3.decoder.ffmpeg;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * CupCall: folds decoded float PCM down to stereo and writes a 24-bit WAV.
 *
 * <p>Samples go to a temporary float file first. The level is lowered for the whole track, and only
 * when the fold-down would clip.
 */
final class StereoWavWriter implements Closeable {
  private static final float HALF_POWER = 0.70710678f;
  private static final int MAX_24_BIT = 8388607;
  private static final int HEADER_BYTES = 44;
  private static final int BLOCK_BYTES = 48 * 1024;

  private final File scratch;
  private final OutputStream scratchOut;
  private byte[] block = new byte[0];
  private long frames;
  private float peak;

  StereoWavWriter(File scratch) throws IOException {
    this.scratch = scratch;
    scratchOut = new BufferedOutputStream(new FileOutputStream(scratch), 1 << 16);
  }

  /** Channel layouts FFmpeg reports for AC-3 that can be told apart by their channel count. */
  static boolean supportsChannels(int channels) {
    return channels == 1 || channels == 2 || channels == 6;
  }

  /** Adds interleaved native-endian float samples. */
  void write(ByteBuffer pcm, int channels) throws IOException {
    if (!supportsChannels(channels)) {
      throw new IOException("Unsupported channel count: " + channels);
    }
    ByteBuffer in = pcm.order(ByteOrder.nativeOrder());
    int count = in.remaining() / (4 * channels);
    if (block.length < count * 8) block = new byte[count * 8];
    ByteBuffer out = ByteBuffer.wrap(block).order(ByteOrder.LITTLE_ENDIAN);
    for (int i = 0; i < count; i++) {
      float left = in.getFloat();
      float right = left;
      if (channels >= 2) right = in.getFloat();
      if (channels == 6) {
        // FL FR FC LFE SL SR. LFE is left out, as in the standard stereo fold-down.
        float center = in.getFloat() * HALF_POWER;
        in.getFloat();
        left += center + in.getFloat() * HALF_POWER;
        right += center + in.getFloat() * HALF_POWER;
      }
      peak = Math.max(peak, Math.max(Math.abs(left), Math.abs(right)));
      out.putFloat(left);
      out.putFloat(right);
    }
    scratchOut.write(block, 0, count * 8);
    frames += count;
  }

  void finish(File target, int sampleRate) throws IOException {
    scratchOut.close();
    if (frames == 0) throw new IOException("No audio decoded");
    long dataBytes = frames * 6;
    if (dataBytes > Integer.MAX_VALUE - HEADER_BYTES) throw new IOException("Track too long");
    float scale = (peak > 1f ? 1f / peak : 1f) * MAX_24_BIT;
    byte[] input = new byte[BLOCK_BYTES];
    byte[] output = new byte[BLOCK_BYTES / 4 * 3];
    try (InputStream in = new BufferedInputStream(new FileInputStream(scratch), BLOCK_BYTES);
        OutputStream out = new BufferedOutputStream(new FileOutputStream(target), 1 << 16)) {
      out.write(header(sampleRate, (int) dataBytes));
      long left = frames * 8;
      while (left > 0) {
        int want = (int) Math.min(left, BLOCK_BYTES);
        int got = 0;
        while (got < want) {
          int n = in.read(input, got, want - got);
          if (n < 0) throw new IOException("Scratch file ended early");
          got += n;
        }
        ByteBuffer samples = ByteBuffer.wrap(input, 0, want).order(ByteOrder.LITTLE_ENDIAN);
        int o = 0;
        while (samples.hasRemaining()) {
          int v = Math.round(samples.getFloat() * scale);
          v = Math.max(-MAX_24_BIT, Math.min(MAX_24_BIT, v));
          output[o++] = (byte) v;
          output[o++] = (byte) (v >> 8);
          output[o++] = (byte) (v >> 16);
        }
        out.write(output, 0, o);
        left -= want;
      }
    }
  }

  private static byte[] header(int sampleRate, int dataBytes) {
    ByteBuffer h = ByteBuffer.allocate(HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN);
    h.put(new byte[] {'R', 'I', 'F', 'F'}).putInt(36 + dataBytes);
    h.put(new byte[] {'W', 'A', 'V', 'E', 'f', 'm', 't', ' '}).putInt(16);
    h.putShort((short) 1).putShort((short) 2);
    h.putInt(sampleRate).putInt(sampleRate * 6);
    h.putShort((short) 6).putShort((short) 24);
    h.put(new byte[] {'d', 'a', 't', 'a'}).putInt(dataBytes);
    return h.array();
  }

  @Override
  public void close() throws IOException {
    try {
      scratchOut.close();
    } finally {
      scratch.delete();
    }
  }
}
