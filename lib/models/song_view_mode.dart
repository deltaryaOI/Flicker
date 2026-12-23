/// Song library display mode used across Songs UI and persistence.
enum SongViewMode { orbit, list }

extension SongViewModeX on SongViewMode {
  String get storageValue {
    switch (this) {
      case SongViewMode.orbit:
        return 'orbit';
      case SongViewMode.list:
        return 'list';
    }
  }

  static SongViewMode fromStorageValue(String? value) {
    switch (value) {
      case 'orbit':
        return SongViewMode.orbit;
      case 'list':
      default:
        return SongViewMode.list;
    }
  }
}
