import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_svg/flutter_svg.dart';
import 'package:flick/core/theme/app_colors.dart';
import 'package:flick/core/theme/app_system_ui.dart';
import 'package:flick/providers/onboarding_provider.dart';
import 'package:flick/providers/music_folder_import_provider.dart';
import 'package:flick/providers/songs_provider.dart';
import 'package:flick/widgets/common/music_folder_import_panel.dart';

/// One-page welcome: pick the music folder, then go straight into the app.
class OnboardingScreen extends ConsumerStatefulWidget {
  const OnboardingScreen({super.key});

  @override
  ConsumerState<OnboardingScreen> createState() => _OnboardingScreenState();
}

class _OnboardingScreenState extends ConsumerState<OnboardingScreen> {
  bool _done = false;

  void _enterApp() {
    if (_done || !mounted) return;
    _done = true;
    ref.read(onboardingCompletedProvider.notifier).complete();
    if (Navigator.of(context).canPop()) Navigator.of(context).pop();
  }

  @override
  Widget build(BuildContext context) {
    ref.listen(musicFolderImportProvider.select((s) => s.status), (_, status) {
      if (status == MusicFolderImportStatus.imported) _enterApp();
    });
    final busy = ref.watch(musicFolderImportProvider).isBusy;
    final hasMusic = (ref.watch(librarySongCountProvider).value ?? 0) > 0;

    return AnnotatedRegion<SystemUiOverlayStyle>(
      value: AppSystemUi.forBackground(AppColors.background),
      child: Scaffold(
        backgroundColor: AppColors.background,
        body: SafeArea(
          child: Center(
            child: SingleChildScrollView(
              padding: const EdgeInsets.all(28),
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 480),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    Center(
                      child: Container(
                        width: 140,
                        height: 140,
                        padding: const EdgeInsets.all(26),
                        decoration: const BoxDecoration(
                          color: AppColors.accent,
                          shape: BoxShape.circle,
                        ),
                        child: SvgPicture.asset(
                          'assets/icons/flicklogo_svg.svg',
                          colorFilter: const ColorFilter.mode(
                            AppColors.background,
                            BlendMode.srcIn,
                          ),
                        ),
                      ),
                    ),
                    const SizedBox(height: 32),
                    const Text(
                      'Welcome to CupCall',
                      textAlign: TextAlign.center,
                      style: TextStyle(
                        fontFamily: 'Nunito',
                        fontSize: 32,
                        fontWeight: FontWeight.w700,
                        color: AppColors.textPrimary,
                      ),
                    ),
                    const SizedBox(height: 8),
                    const Text(
                      'Flick, but with Dolby Digital (AC3 / E-AC3) support',
                      textAlign: TextAlign.center,
                      style: TextStyle(
                        fontFamily: 'Nunito',
                        fontSize: 16,
                        color: AppColors.textSecondary,
                      ),
                    ),
                    const SizedBox(height: 40),
                    const MusicFolderImportPanel(
                      foreground: AppColors.textPrimary,
                      accent: AppColors.accent,
                      accentForeground: AppColors.background,
                    ),
                    const SizedBox(height: 16),
                    if (!busy)
                      TextButton(
                        onPressed: _enterApp,
                        style: TextButton.styleFrom(
                          foregroundColor: AppColors.textSecondary,
                          minimumSize: const Size(48, 48),
                        ),
                        child: Text(hasMusic ? 'Masuk' : 'Lewati dulu'),
                      ),
                  ],
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
