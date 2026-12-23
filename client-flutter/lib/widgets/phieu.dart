import 'dart:math' as math;
import 'package:flutter/material.dart';
import '../theme/app_theme.dart';
import '../utils/constants.dart';
import '../utils/dinh_dang.dart';

// Khung "phiếu": nền trắng, viền mảnh, chia 2 phần bằng đường xé răng cưa.
// Phần trên = dịch vụ + trạng thái, phần dưới = thông tin phụ (giờ, địa chỉ, thợ).
class Phieu extends StatelessWidget {
  final Widget tren;
  final Widget? duoi;
  final VoidCallback? onTap;
  final Widget? dau; // con dấu đè lên góc phải phiếu (đơn xong / hủy)
  const Phieu({super.key, required this.tren, this.duoi, this.onTap, this.dau});

  @override
  Widget build(BuildContext context) {
    final r = BorderRadius.circular(AppTheme.radius);
    return Stack(
      clipBehavior: Clip.none,
      children: [
        Material(
          color: AppTheme.surface,
          shape: RoundedRectangleBorder(borderRadius: r, side: const BorderSide(color: AppTheme.border)),
          child: InkWell(
            borderRadius: r,
            onTap: onTap,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Padding(padding: const EdgeInsets.fromLTRB(16, 14, 16, 12), child: tren),
                if (duoi != null) ...[
                  const DuongXe(),
                  Padding(padding: const EdgeInsets.fromLTRB(16, 10, 16, 14), child: duoi),
                ],
              ],
            ),
          ),
        ),
        if (dau != null) Positioned(right: 14, bottom: 6, child: IgnorePointer(child: dau!)),
      ],
    );
  }
}

// Đường xé: 2 lỗ khuyết ở mép + nét đứt ở giữa, như cuống phiếu
class DuongXe extends StatelessWidget {
  final Color nen;
  const DuongXe({super.key, this.nen = AppTheme.bg});
  @override
  Widget build(BuildContext context) => SizedBox(height: 14, width: double.infinity, child: CustomPaint(painter: _DuongXePainter(nen)));
}

class _DuongXePainter extends CustomPainter {
  final Color nen;
  _DuongXePainter(this.nen);
  @override
  void paint(Canvas canvas, Size size) {
    const r = 7.0;
    final y = size.height / 2;
    final fill = Paint()..color = nen;
    final vien = Paint()
      ..color = AppTheme.border
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1;
    // Lỗ khuyết trái/phải: tô màu nền đè lên viền phiếu rồi vẽ lại nửa vòng viền phía trong
    canvas.drawCircle(Offset(0, y), r + 1, fill);
    canvas.drawCircle(Offset(size.width, y), r + 1, fill);
    canvas.drawArc(Rect.fromCircle(center: Offset(0, y), radius: r), -math.pi / 2, math.pi, false, vien);
    canvas.drawArc(Rect.fromCircle(center: Offset(size.width, y), radius: r), math.pi / 2, math.pi, false, vien);
    // Nét đứt
    final net = Paint()
      ..color = AppTheme.border
      ..strokeWidth = 1.2;
    for (double x = r + 8; x < size.width - r - 8; x += 9) {
      canvas.drawLine(Offset(x, y), Offset(math.min(x + 5, size.width - r - 8), y), net);
    }
  }

  @override
  bool shouldRepaint(covariant _DuongXePainter old) => old.nen != nen;
}

// Con dấu tròn "HOÀN TẤT" / "ĐÃ HỦY" nghiêng như đóng tay.
// Lúc hiện lần đầu: dấu đập xuống (to → vừa, mờ → rõ). Tắt hiệu ứng nếu máy bật "giảm chuyển động".
class ConDau extends StatelessWidget {
  final String trangThai;
  final String? ngay;
  final double size;
  final bool dongDau; // true = chạy hiệu ứng đóng dấu
  const ConDau({super.key, required this.trangThai, this.ngay, this.size = 84, this.dongDau = false});

  static bool coDau(String trangThai) => trangThai == AppConstants.stHoanTat || trangThai == AppConstants.stHuy;

  @override
  Widget build(BuildContext context) {
    final tt = TrangThaiDon.of(trangThai);
    final mau = tt.mau.withValues(alpha: 0.82);
    final dau = Transform.rotate(
      angle: -0.21,
      child: Container(
        width: size,
        height: size,
        decoration: BoxDecoration(shape: BoxShape.circle, border: Border.all(color: mau, width: 2.4)),
        padding: const EdgeInsets.all(3.5),
        child: Container(
          decoration: BoxDecoration(shape: BoxShape.circle, border: Border.all(color: mau, width: 1)),
          alignment: Alignment.center,
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(
                trangThai == AppConstants.stHuy ? 'ĐÃ HỦY' : 'HOÀN TẤT',
                style: TextStyle(color: mau, fontWeight: FontWeight.w800, fontSize: size * 0.135, letterSpacing: 0.8),
              ),
              if (ngay != null) ...[
                Container(margin: const EdgeInsets.symmetric(vertical: 2), width: size * 0.5, height: 1, color: mau),
                Text(ngay!, style: TextStyle(color: mau, fontWeight: FontWeight.w600, fontSize: size * 0.11, fontFeatures: AppTheme.soDeu)),
              ],
            ],
          ),
        ),
      ),
    );
    final tat = MediaQuery.maybeDisableAnimationsOf(context) ?? false;
    if (!dongDau || tat) return dau;
    return TweenAnimationBuilder<double>(
      tween: Tween(begin: 0, end: 1),
      duration: const Duration(milliseconds: 380),
      curve: Curves.easeOutExpo,
      builder: (_, v, child) => Opacity(opacity: v.clamp(0, 1), child: Transform.scale(scale: 1.45 - 0.45 * v, child: child)),
      child: dau,
    );
  }
}

// Chip trạng thái: chấm màu + nhãn, nền nhạt cùng màu
class StatusChip extends StatelessWidget {
  final String status;
  final bool compact;
  const StatusChip({super.key, required this.status, this.compact = false});

  @override
  Widget build(BuildContext context) {
    final tt = TrangThaiDon.of(status);
    return Container(
      padding: EdgeInsets.symmetric(horizontal: compact ? 8 : 10, vertical: compact ? 4 : 5),
      decoration: BoxDecoration(color: tt.nen, borderRadius: BorderRadius.circular(20)),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Container(width: 6, height: 6, decoration: BoxDecoration(color: tt.mau, shape: BoxShape.circle)),
          const SizedBox(width: 6),
          Text(tt.nhan, style: TextStyle(color: tt.mau, fontWeight: FontWeight.w600, fontSize: compact ? 12 : 13)),
        ],
      ),
    );
  }
}

// Tiến trình ngang thu gọn (4 đoạn) cho thẻ đơn đang chạy ở trang chủ
class TienTrinhNgang extends StatelessWidget {
  final String trangThai;
  const TienTrinhNgang({super.key, required this.trangThai});
  static const buoc = [AppConstants.stChoNhan, AppConstants.stDaNhan, AppConstants.stDangLam, AppConstants.stHoanTat];

  @override
  Widget build(BuildContext context) {
    final idx = buoc.indexOf(trangThai);
    final mau = TrangThaiDon.of(trangThai).mau;
    return Row(
      children: List.generate(buoc.length, (i) {
        return Expanded(
          child: Container(
            height: 4,
            margin: EdgeInsets.only(right: i == buoc.length - 1 ? 0 : 4),
            decoration: BoxDecoration(color: i <= idx ? mau : AppTheme.border, borderRadius: BorderRadius.circular(2)),
          ),
        );
      }),
    );
  }
}
