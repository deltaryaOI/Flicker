import 'package:flutter/services.dart';

/// AC-3 / E-AC-3 inside M4A or MP4 looks like any other M4A by name, so the
/// Android side reads the file's boxes. Results are kept for the app session.
class DolbyProbe {
  DolbyProbe._();

  static const _channel = MethodChannel('com.mossapps.flick/storage');
  static const _containers = {'m4a', 'm4b', 'mp4'};
  static final Map<String, bool> _results = <String, bool>{};

  static bool isKnownDolby(String? path) => _results[path] ?? false;

  static bool needsProbe(String? path, String fileType) {
    if (path == null || _results.containsKey(path)) return false;
    if (path.startsWith('http://') || path.startsWith('https://')) return false;
    return _containers.contains(fileType.toLowerCase()) ||
        _containers.contains(path.split('.').last.toLowerCase());
  }

  static Future<void> ensure(String? path, String fileType) async {
    if (!needsProbe(path, fileType)) return;
    try {
      _results[path!] =
          await _channel.invokeMethod<bool>('isDolbyContainer', {
            'path': path,
          }) ??
          false;
    } catch (_) {
      // Unreadable file or no platform side (tests): treat as ordinary audio.
    }
  }

  /// Decodes a local AC-3 / E-AC-3 file to a stereo 24-bit WAV.
  static Future<void> decodeToWav(String sourcePath, String wavPath) =>
      _channel.invokeMethod<void>('decodeDolbyToWav', {
        'source': sourcePath,
        'target': wavPath,
      });
}
