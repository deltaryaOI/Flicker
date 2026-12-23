import 'package:flutter/material.dart';

/// CupCall palette: roasted coffee surfaces, cream text, cup-yellow accent.
class AppColors {
  AppColors._();

  // Primary Background Colors
  static const Color background = Color(0xFF17110C);
  static const Color backgroundLight = Color(0xFF261D15);
  static const Color backgroundDark = Color(0xFF100B08);
  static const Color backgroundBlack = Color(0xFF0C0806);

  // Surface Colors (for cards, containers)
  static const Color surface = Color(0xFF221A13);
  static const Color surfaceLight = Color(0xFF2F241A);
  static const Color surfaceDark = Color(0xFF1A140E);

  // Text Colors
  static const Color textPrimary = Color(0xFFFFF6E6);
  static const Color textSecondary = Color(0xFFCDBBA3);
  static const Color textTertiary = Color(0xFF8F7E69);

  // Accent Colors (subtle silver/white highlights)
  static const Color accent = Color(0xFFFFC629);
  static const Color accentLight = Color(0xFFFFD866);
  static const Color accentDim = Color(0xFFA8842B);

  // Glassmorphism Colors
  static const Color glassBackground = Color(0x0FFFE3B0); // 5% white
  static const Color glassBackgroundStrong = Color(0x29FFE3B0); // 15% white
  static const Color glassBorder = Color(0x1FFFE3B0); // 10% white
  static const Color glassBorderStrong = Color(0x3DFFE3B0); // 20% white

  // State Colors
  static const Color activeState = Color(0xFFFFC629);
  static const Color inactiveState = Color(0xFF7C6C59);

  // Error / destructive colors
  static const Color error = Color(0xFFCF6679);
  static const Color errorDim = Color(0x29CF6679); // 16% for fills
  static const Color errorBorder = Color(0x59CF6679); // 35% for borders

  // Success / positive state colors
  static const Color success = Color(0xFF4CC38A);
  static const Color onSuccess = Color(0xFF08150E);

  // Gradient definitions
  static const LinearGradient backgroundGradient = LinearGradient(
    begin: Alignment.topCenter,
    end: Alignment.bottomCenter,
    colors: [background, backgroundDark],
  );

  static const LinearGradient surfaceGradient = LinearGradient(
    begin: Alignment.topLeft,
    end: Alignment.bottomRight,
    colors: [surfaceLight, surface],
  );

  static const RadialGradient glowGradient = RadialGradient(
    colors: [Color(0x24FFC629), Color(0x00FFC629)],
  );

  // Milestone tier accent colors (subtle, glass-friendly tints).
  static const Color milestoneBronze = Color(0xFFC9956B);
  static const Color milestoneSilver = Color(0xFFB8C4D0);
  static const Color milestoneGold = Color(0xFFD4B265);
  static const Color milestoneSapphire = Color(0xFF8BB8FF);
  static const Color milestoneAmethyst = Color(0xFFC4A3FF);
  // Capper for the top song tier (10k) — caps the six-rung gem ladder.
  static const Color milestoneEmerald = Color(0xFF7FD3A0);
}
