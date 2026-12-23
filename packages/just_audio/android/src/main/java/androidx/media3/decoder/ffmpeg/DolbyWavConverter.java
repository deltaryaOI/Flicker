package androidx.media3.decoder.ffmpeg;

import android.content.Context;
import android.media.MediaFormat;
import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.decoder.DecoderInputBuffer;
import androidx.media3.decoder.SimpleDecoderOutputBuffer;
import androidx.media3.exoplayer.MediaExtractorCompat;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;

/**
 * CupCall: decodes an AC-3 / E-AC-3 file to a stereo 24-bit WAV, so the USB engine can send the
 * decoded PCM to a DAC. Lives in this package because {@link FfmpegAudioDecoder} is package-private.
 */
public final class DolbyWavConverter {
  private static final int BUFFERS = 8;
  private static final int INPUT_BYTES = 8 * 1024;

  private DolbyWavConverter() {}

  /** Blocks until done. Call it off the main thread. {@code target} is only created on success. */
  public static void convert(Context context, String sourcePath, String targetPath)
      throws Exception {
    File target = new File(targetPath);
    // Kept out of the target folder: the WAV cache there deletes files it does not know.
    File scratch = new File(context.getCacheDir(), target.getName() + ".f32");
    File partial = new File(context.getCacheDir(), target.getName() + ".part");
    MediaExtractorCompat extractor = new MediaExtractorCompat(context);
    FfmpegAudioDecoder decoder = null;
    try (FileInputStream source = new FileInputStream(sourcePath);
        StereoWavWriter writer = new StereoWavWriter(scratch)) {
      extractor.setDataSource(source.getFD());
      Format format = selectDolbyTrack(extractor);
      decoder = new FfmpegAudioDecoder(format, BUFFERS, BUFFERS, INPUT_BYTES, true);
      decode(extractor, decoder, writer);
      writer.finish(partial, decoder.getSampleRate());
      if (!partial.renameTo(target)) throw new IOException("Could not save the decoded file");
    } finally {
      partial.delete();
      if (decoder != null) decoder.release();
      extractor.release();
    }
  }

  private static Format selectDolbyTrack(MediaExtractorCompat extractor) throws IOException {
    for (int i = 0; i < extractor.getTrackCount(); i++) {
      MediaFormat track = extractor.getTrackFormat(i);
      String mime = track.getString(MediaFormat.KEY_MIME);
      if (mime == null) continue;
      String codec = FfmpegLibrary.getCodecName(mime);
      if (!"ac3".equals(codec) && !"eac3".equals(codec)) continue;
      extractor.selectTrack(i);
      return new Format.Builder()
          .setSampleMimeType(mime)
          .build();
    }
    throw new IOException("No AC-3 or E-AC-3 track");
  }

  private static void decode(
      MediaExtractorCompat extractor, FfmpegAudioDecoder decoder, StereoWavWriter writer)
      throws Exception {
    boolean inputEnded = false;
    while (true) {
      boolean progressed = false;
      if (!inputEnded) {
        DecoderInputBuffer input = decoder.dequeueInputBuffer();
        if (input != null) {
          inputEnded = !fill(input, extractor);
          decoder.queueInputBuffer(input);
          progressed = true;
        }
      }
      SimpleDecoderOutputBuffer output = decoder.dequeueOutputBuffer();
      if (output != null) {
        boolean ended = output.isEndOfStream();
        if (!ended && output.data != null) writer.write(output.data, decoder.getChannelCount());
        output.release();
        if (ended) return;
        progressed = true;
      }
      if (!progressed) Thread.sleep(1);
    }
  }

  /** Reads one sample. Returns false, and marks the buffer, at the end of the file. */
  private static boolean fill(DecoderInputBuffer input, MediaExtractorCompat extractor) {
    input.clear();
    int size = (int) extractor.getSampleSize();
    if (size < 0) {
      input.addFlag(C.BUFFER_FLAG_END_OF_STREAM);
      return false;
    }
    input.timeUs = extractor.getSampleTime();
    input.ensureSpaceForWrite(size);
    ByteBuffer data = input.data;
    extractor.readSampleData(data, 0);
    data.position(0);
    data.limit(size);
    extractor.advance();
    return true;
  }
}
