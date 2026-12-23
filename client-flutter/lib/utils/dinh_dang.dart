import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import '../theme/app_theme.dart';
import 'constants.dart';

// Định dạng dùng chung cho mọi màn: tiền, giờ, số phiếu, trạng thái đơn.
class DinhDang {
  static final _tien = NumberFormat('#,##0', 'vi_VN');
  static const _thu = ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN'];

  // 200000 → "200.000 đ"
  static String tien(int v) => '${_tien.format(v)} đ';

  // 126 → "Số 000126" (giống số in đỏ trên phiếu dịch vụ)
  static String soPhieu(int id) => 'Số ${id.toString().padLeft(6, '0')}';

  // Giờ máy của người dùng: "13:22 · T2, 21/12". Năm chỉ hiện khi khác năm nay.
  static String gio(DateTime t) {
    final l = t.toLocal();
    final nam = l.year == DateTime.now().year ? '' : '/${l.year}';
    return '${DateFormat('HH:mm').format(l)} · ${_thu[l.weekday - 1]}, ${DateFormat('dd/MM').format(l)}$nam';
  }

  // Chuỗi ISO từ server; chuỗi lạ thì trả nguyên để không mất thông tin
  static String gioIso(String? iso) {
    if (iso == null || iso.isEmpty) return '';
    final t = DateTime.tryParse(iso);
    return t == null ? iso : gio(t);
  }

  // Bỏ dấu + chữ thường, để gõ "thong cong" vẫn tìm ra "Thông cống"
  static String khongDau(String s) {
    const co = 'àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ';
    const khong = 'aaaaaaaaaaaaaaaaaeeeeeeeeeeeiiiiiooooooooooooooooouuuuuuuuuuuyyyyyd';
    final b = StringBuffer();
    for (final ch in s.toLowerCase().split('')) {
      final i = co.indexOf(ch);
      b.write(i >= 0 ? khong[i] : ch);
    }
    return b.toString();
  }

  // Tên có đủ mọi từ đã gõ (không cần liền nhau): "thong cong" khớp "Thông tắc cống, lavabo"
  static bool khop(String ten, String goTim) {
    final t = khongDau(ten);
    return khongDau(goTim).split(RegExp(r'\s+')).where((w) => w.isNotEmpty).every(t.contains);
  }

  // "12 Lê Lợi, Quận 1" + "Quận 1" → không ghi "Quận 1" hai lần
  static String diaChi(String diaChi, String khuVuc) {
    if (khuVuc.isEmpty || diaChi.toLowerCase().contains(khuVuc.toLowerCase())) return diaChi;
    return diaChi.isEmpty ? khuVuc : '$diaChi, $khuVuc';
  }

  // "Nguyễn Thị Khách" → "K" (chữ cái của tên, theo cách gọi tên người Việt)
  static String chuCai(String hoTen) {
    final parts = hoTen.trim().split(RegExp(r'\s+'));
    if (parts.isEmpty || parts.last.isEmpty) return '?';
    return parts.last.characters.first.toUpperCase();
  }
}

// Trạng thái đơn: nhãn + màu + biểu tượng, dùng chung cho chip, phiếu, tiến trình
class TrangThaiDon {
  final String ma;
  final String nhan;
  final Color mau;
  final Color nen;
  final IconData icon;
  const TrangThaiDon(this.ma, this.nhan, this.mau, this.nen, this.icon);

  static TrangThaiDon of(String ma) {
    switch (ma) {
      case AppConstants.stDaNhan:
        return const TrangThaiDon(AppConstants.stDaNhan, 'Thợ đã nhận', AppTheme.primary, AppTheme.primarySoft, Icons.person_pin_circle_outlined);
      case AppConstants.stDangLam:
        return const TrangThaiDon(AppConstants.stDangLam, 'Đang sửa', AppTheme.warning, AppTheme.warningSoft, Icons.handyman_outlined);
      case AppConstants.stHoanTat:
        return const TrangThaiDon(AppConstants.stHoanTat, 'Hoàn tất', AppTheme.success, AppTheme.successSoft, Icons.check_circle_outline_rounded);
      case AppConstants.stHuy:
        return const TrangThaiDon(AppConstants.stHuy, 'Đã hủy', AppTheme.danger, AppTheme.dangerSoft, Icons.block_rounded);
      default:
        return const TrangThaiDon(AppConstants.stChoNhan, 'Chờ thợ nhận', Color(0xFF4F5970), Color(0xFFE9ECF2), Icons.hourglass_empty_rounded);
    }
  }

  // Đơn còn đang chạy (chưa xong, chưa hủy)
  static bool dangChay(String ma) => ma != AppConstants.stHoanTat && ma != AppConstants.stHuy;

  // Thứ tự ưu tiên khi xếp đơn đang chạy: việc đang làm lên đầu
  static int uuTien(String ma) =>
      const {
        AppConstants.stDangLam: 0,
        AppConstants.stDaNhan: 1,
        AppConstants.stChoNhan: 2,
        AppConstants.stHoanTat: 3,
        AppConstants.stHuy: 4,
      }[ma] ??
      5;
}

// Biểu tượng theo tên danh mục (server không có cột icon)
IconData iconDanhMuc(String ten) {
  final s = ten.toLowerCase();
  if (s.contains('điện')) return Icons.bolt_rounded;
  if (s.contains('nước')) return Icons.water_drop_outlined;
  // "Máy giặt - Tủ lạnh" cũng chứa chữ "lạnh" → xét máy giặt trước máy lạnh
  if (s.contains('giặt') || s.contains('gia dụng')) return Icons.local_laundry_service_outlined;
  if (s.contains('lạnh') || s.contains('điều hòa')) return Icons.ac_unit_rounded;
  if (s.contains('sơn') || s.contains('thấm')) return Icons.format_paint_outlined;
  if (s.contains('khóa') || s.contains('cửa')) return Icons.vpn_key_outlined;
  return Icons.handyman_outlined;
}

// Ảnh minh họa có sẵn của danh mục (assets/danh_muc), cùng thứ tự so khớp với iconDanhMuc.
// Danh mục mới không khớp → null (nơi gọi hiện icon thay ảnh).
String? anhDanhMuc(String? ten) {
  final s = (ten ?? '').toLowerCase();
  if (s.isEmpty) return null;
  if (s.contains('điện')) return 'assets/danh_muc/dm_dien.jpg';
  if (s.contains('nước')) return 'assets/danh_muc/dm_nuoc.jpg';
  if (s.contains('giặt') || s.contains('gia dụng')) return 'assets/danh_muc/dm_may_giat.jpg';
  if (s.contains('lạnh') || s.contains('điều hòa')) return 'assets/danh_muc/dm_may_lanh.jpg';
  if (s.contains('sơn') || s.contains('thấm')) return 'assets/danh_muc/dm_son.jpg';
  if (s.contains('khóa') || s.contains('cửa')) return 'assets/danh_muc/dm_khoa_cua.jpg';
  return null;
}
