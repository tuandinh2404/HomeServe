import 'package:flutter/material.dart';

// Bộ màu "Phiếu sửa chữa": xanh mực than (màu chữ trên phiếu giấy than) làm màu chính,
// nền xám xanh như giấy phiếu, đỏ con dấu cho hủy / vượt trần.
// Màu trạng thái chỉ dùng đúng nghĩa: chờ = xám, đã nhận = mực, đang làm = hổ phách, xong = xanh lá.
class AppTheme {
  // Ghi rõ Roboto (font hệ thống Android) cho cả kiểu chữ của nút, chip, thanh tiêu đề:
  // các kiểu này không thừa hưởng font từ textTheme
  static const String _font = 'Roboto';

  // Màu chính
  static const Color primary = Color(0xFF23408E); // xanh mực than
  static const Color primaryDark = Color(0xFF172B63);
  static const Color primarySoft = Color(0xFFE3E9F7); // nền nhạt của màu chính (chip chọn, avatar)

  // Nền và chữ
  static const Color bg = Color(0xFFF1F3F7);
  static const Color surface = Colors.white;
  static const Color surfaceAlt = Color(0xFFF6F7FA);
  static const Color border = Color(0xFFDDE2EA);
  static const Color text = Color(0xFF141A26);
  static const Color text2 = Color(0xFF4A5366);
  static const Color muted = Color(0xFF6B7385);

  // Trạng thái
  static const Color danger = Color(0xFFC2362B); // đỏ con dấu
  static const Color dangerSoft = Color(0xFFFBE7E5);
  static const Color success = Color(0xFF1E7A46);
  static const Color successSoft = Color(0xFFE1F2E7);
  static const Color warning = Color(0xFF9A5B00);
  static const Color warningSoft = Color(0xFFFFF0D4);
  static const Color star = Color(0xFFE5A100);

  // Tên cũ, giữ để code chưa đổi vẫn chạy
  static const Color accent = star;
  static const Color info = primary;

  static const double radiusSm = 10;
  static const double radius = 14;
  static const double radiusLg = 20;

  // Số tiền, mã đơn: chữ số đều nhau để các cột thẳng hàng
  static const List<FontFeature> soDeu = [FontFeature.tabularFigures()];

  static ThemeData light() {
    final scheme = ColorScheme.fromSeed(seedColor: primary).copyWith(
      primary: primary,
      onPrimary: Colors.white,
      primaryContainer: primarySoft,
      onPrimaryContainer: primaryDark,
      secondaryContainer: primarySoft,
      onSecondaryContainer: primaryDark,
      error: danger,
      surface: surface,
      onSurface: text,
      onSurfaceVariant: text2,
      outline: border,
      outlineVariant: border,
      surfaceContainerLowest: surface,
      surfaceContainerLow: surface,
      surfaceContainer: surface,
      surfaceContainerHigh: surface,
      surfaceContainerHighest: surfaceAlt,
    );
    final base = ThemeData(useMaterial3: true, colorScheme: scheme, fontFamily: _font);
    final t = base.textTheme;
    return base.copyWith(
      scaffoldBackgroundColor: bg,
      // Bỏ hiệu ứng mờ dần khi chuyển trang mặc định, dùng kiểu trượt chuẩn Android
      pageTransitionsTheme: const PageTransitionsTheme(builders: {
        TargetPlatform.android: FadeForwardsPageTransitionsBuilder(),
      }),
      appBarTheme: const AppBarTheme(
        backgroundColor: bg,
        foregroundColor: text,
        surfaceTintColor: Colors.transparent,
        elevation: 0,
        scrolledUnderElevation: 0,
        centerTitle: false,
        titleTextStyle: TextStyle(fontFamily: _font, fontSize: 20, fontWeight: FontWeight.w600, color: text),
      ),
      cardTheme: CardThemeData(
        color: surface,
        elevation: 0,
        margin: EdgeInsets.zero,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(radius), side: const BorderSide(color: border)),
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: surface,
        border: OutlineInputBorder(borderRadius: BorderRadius.circular(radiusSm), borderSide: const BorderSide(color: border)),
        enabledBorder: OutlineInputBorder(borderRadius: BorderRadius.circular(radiusSm), borderSide: const BorderSide(color: border)),
        focusedBorder: OutlineInputBorder(borderRadius: BorderRadius.circular(radiusSm), borderSide: const BorderSide(color: primary, width: 1.6)),
        errorBorder: OutlineInputBorder(borderRadius: BorderRadius.circular(radiusSm), borderSide: const BorderSide(color: danger)),
        focusedErrorBorder: OutlineInputBorder(borderRadius: BorderRadius.circular(radiusSm), borderSide: const BorderSide(color: danger, width: 1.6)),
        contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 16),
        labelStyle: const TextStyle(fontFamily: _font, color: text2, fontSize: 15),
        floatingLabelStyle: const TextStyle(fontFamily: _font, color: primary, fontSize: 15),
        hintStyle: const TextStyle(fontFamily: _font, color: muted, fontSize: 15),
        prefixIconColor: muted,
        suffixIconColor: muted,
        errorStyle: const TextStyle(fontFamily: _font, color: danger, fontSize: 12.5),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          backgroundColor: primary,
          foregroundColor: Colors.white,
          disabledBackgroundColor: border,
          disabledForegroundColor: muted,
          minimumSize: const Size.fromHeight(52),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(radius)),
          textStyle: const TextStyle(fontFamily: _font, fontWeight: FontWeight.w600, fontSize: 16),
        ),
      ),
      elevatedButtonTheme: ElevatedButtonThemeData(
        style: ElevatedButton.styleFrom(
          backgroundColor: primary,
          foregroundColor: Colors.white,
          minimumSize: const Size.fromHeight(52),
          elevation: 0,
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(radius)),
          textStyle: const TextStyle(fontFamily: _font, fontWeight: FontWeight.w600, fontSize: 16),
        ),
      ),
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(
          foregroundColor: primary,
          minimumSize: const Size.fromHeight(52),
          side: const BorderSide(color: border),
          backgroundColor: surface,
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(radius)),
          textStyle: const TextStyle(fontFamily: _font, fontWeight: FontWeight.w600, fontSize: 16),
        ),
      ),
      textButtonTheme: TextButtonThemeData(
        style: TextButton.styleFrom(
          foregroundColor: primary,
          minimumSize: const Size(48, 44),
          textStyle: const TextStyle(fontFamily: _font, fontWeight: FontWeight.w600, fontSize: 14.5),
        ),
      ),
      chipTheme: ChipThemeData(
        backgroundColor: surface,
        selectedColor: primary,
        secondarySelectedColor: primary,
        checkmarkColor: Colors.white,
        showCheckmark: false,
        labelStyle: const TextStyle(fontFamily: _font, fontSize: 14, fontWeight: FontWeight.w500, color: text),
        secondaryLabelStyle: const TextStyle(fontFamily: _font, fontSize: 14, fontWeight: FontWeight.w600, color: Colors.white),
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
        side: const BorderSide(color: border),
        shape: const StadiumBorder(),
      ),
      navigationBarTheme: NavigationBarThemeData(
        backgroundColor: surface,
        surfaceTintColor: Colors.transparent,
        indicatorColor: primarySoft,
        elevation: 0,
        height: 68,
        labelTextStyle: WidgetStateProperty.resolveWith((s) {
          final on = s.contains(WidgetState.selected);
          return TextStyle(fontFamily: _font, fontSize: 12.5, fontWeight: on ? FontWeight.w600 : FontWeight.w500, color: on ? primaryDark : muted);
        }),
        iconTheme: WidgetStateProperty.resolveWith((s) {
          final on = s.contains(WidgetState.selected);
          return IconThemeData(color: on ? primaryDark : muted, size: 24);
        }),
      ),
      floatingActionButtonTheme: const FloatingActionButtonThemeData(
        backgroundColor: primary,
        foregroundColor: Colors.white,
        elevation: 2,
        highlightElevation: 3,
        extendedTextStyle: TextStyle(fontFamily: _font, fontWeight: FontWeight.w600, fontSize: 15.5),
      ),
      snackBarTheme: SnackBarThemeData(
        behavior: SnackBarBehavior.floating,
        backgroundColor: text,
        contentTextStyle: const TextStyle(fontFamily: _font, color: Colors.white, fontSize: 14.5),
        actionTextColor: const Color(0xFFB9C8F0),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(radiusSm)),
      ),
      dialogTheme: DialogThemeData(
        backgroundColor: surface,
        surfaceTintColor: Colors.transparent,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(radiusLg)),
        titleTextStyle: const TextStyle(fontFamily: _font, fontSize: 20, fontWeight: FontWeight.w600, color: text),
        contentTextStyle: const TextStyle(fontFamily: _font, fontSize: 15, color: text2, height: 1.45),
      ),
      progressIndicatorTheme: const ProgressIndicatorThemeData(color: primary),
      dividerTheme: const DividerThemeData(color: border, thickness: 1, space: 1),
      textTheme: t.copyWith(
        headlineMedium: const TextStyle(fontFamily: _font, fontSize: 26, fontWeight: FontWeight.w700, color: text, letterSpacing: -0.4, height: 1.2),
        headlineSmall: const TextStyle(fontFamily: _font, fontSize: 22, fontWeight: FontWeight.w700, color: text, letterSpacing: -0.2, height: 1.25),
        titleLarge: const TextStyle(fontFamily: _font, fontSize: 19, fontWeight: FontWeight.w600, color: text, height: 1.3),
        titleMedium: const TextStyle(fontFamily: _font, fontSize: 16, fontWeight: FontWeight.w600, color: text, height: 1.3),
        titleSmall: const TextStyle(fontFamily: _font, fontSize: 14, fontWeight: FontWeight.w600, color: text2, height: 1.3),
        bodyLarge: const TextStyle(fontFamily: _font, fontSize: 16, color: text, height: 1.45),
        bodyMedium: const TextStyle(fontFamily: _font, fontSize: 14.5, color: text2, height: 1.45),
        bodySmall: const TextStyle(fontFamily: _font, fontSize: 13, color: muted, height: 1.35),
        labelLarge: const TextStyle(fontFamily: _font, fontSize: 14.5, fontWeight: FontWeight.w600, color: text),
      ).apply(fontFamily: _font),
    );
  }
}
