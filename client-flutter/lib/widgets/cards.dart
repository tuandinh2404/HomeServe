import 'package:flutter/material.dart';
import '../models/service.dart';
import '../models/service_request.dart';
import '../theme/app_theme.dart';
import '../utils/dinh_dang.dart';
import 'phieu.dart';

// Một dòng dịch vụ trong danh sách: tên + khoảng giá. Đặt trong NhomDong.
class ServiceRow extends StatelessWidget {
  final Service service;
  final VoidCallback? onTap;
  final String? phu; // dòng phụ (vd tên danh mục khi đang tìm kiếm)
  const ServiceRow({super.key, required this.service, this.onTap, this.phu});

  @override
  Widget build(BuildContext context) {
    final s = service;
    return InkWell(
      onTap: onTap,
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
        child: Row(
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(s.ten, style: const TextStyle(fontSize: 15.5, fontWeight: FontWeight.w600, color: AppTheme.text)),
                  const SizedBox(height: 3),
                  Text(
                    phu ?? 'Tính theo ${s.donVi}',
                    style: Theme.of(context).textTheme.bodySmall,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                  ),
                ],
              ),
            ),
            const SizedBox(width: 12),
            Column(
              crossAxisAlignment: CrossAxisAlignment.end,
              children: [
                Text('từ ${DinhDang.tien(s.giaSan)}',
                    style: const TextStyle(fontSize: 14.5, fontWeight: FontWeight.w600, color: AppTheme.text, fontFeatures: AppTheme.soDeu)),
                const SizedBox(height: 3),
                Text('tối đa ${DinhDang.tien(s.giaTran)}', style: Theme.of(context).textTheme.bodySmall?.copyWith(fontFeatures: AppTheme.soDeu)),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

// Ô danh mục trên trang chủ: biểu tượng + tên + số dịch vụ
class CategoryTile extends StatelessWidget {
  final ServiceCategory category;
  final VoidCallback? onTap;
  const CategoryTile({super.key, required this.category, this.onTap});

  @override
  Widget build(BuildContext context) {
    return Material(
      color: AppTheme.surface,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(AppTheme.radius), side: const BorderSide(color: AppTheme.border)),
      child: InkWell(
        borderRadius: BorderRadius.circular(AppTheme.radius),
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(12, 14, 12, 12),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Icon(iconDanhMuc(category.ten), color: AppTheme.primary, size: 26),
              const Spacer(),
              Text(category.ten, maxLines: 2, overflow: TextOverflow.ellipsis, style: const TextStyle(fontSize: 14, fontWeight: FontWeight.w600, color: AppTheme.text, height: 1.25)),
              const SizedBox(height: 2),
              Text('${category.soDichVu} dịch vụ', style: Theme.of(context).textTheme.bodySmall?.copyWith(fontSize: 12)),
            ],
          ),
        ),
      ),
    );
  }
}

// Thẻ đơn dạng phiếu: phần trên là dịch vụ + trạng thái, phần dưới là hẹn giờ + địa chỉ.
// Đơn đã xong / đã hủy có con dấu ở góc.
class RequestCard extends StatelessWidget {
  final ServiceRequest request;
  final VoidCallback? onTap;
  const RequestCard({super.key, required this.request, this.onTap});

  @override
  Widget build(BuildContext context) {
    final r = request;
    final coDau = ConDau.coDau(r.trangThai);
    return Phieu(
      onTap: onTap,
      dau: coDau ? ConDau(trangThai: r.trangThai, size: 60) : null,
      tren: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(r.tenDichVu ?? 'Yêu cầu', style: Theme.of(context).textTheme.titleMedium, maxLines: 1, overflow: TextOverflow.ellipsis),
                const SizedBox(height: 3),
                Text(DinhDang.soPhieu(r.id), style: Theme.of(context).textTheme.bodySmall?.copyWith(fontFeatures: AppTheme.soDeu, letterSpacing: 0.3)),
              ],
            ),
          ),
          if (!coDau) ...[const SizedBox(width: 8), StatusChip(status: r.trangThai, compact: true)],
        ],
      ),
      duoi: Padding(
        // chừa chỗ bên phải cho con dấu
        padding: EdgeInsets.only(right: coDau ? 64 : 0),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            if (r.thoiGianMongMuon != null) _dong(context, Icons.event_outlined, 'Hẹn ${DinhDang.gioIso(r.thoiGianMongMuon)}'),
            _dong(context, Icons.place_outlined, DinhDang.diaChi(r.diaChi, r.khuVuc)),
          ],
        ),
      ),
    );
  }

  Widget _dong(BuildContext context, IconData icon, String text) => Padding(
        padding: const EdgeInsets.symmetric(vertical: 2),
        child: Row(
          children: [
            Icon(icon, size: 16, color: AppTheme.muted),
            const SizedBox(width: 8),
            Expanded(child: Text(text, maxLines: 1, overflow: TextOverflow.ellipsis, style: Theme.of(context).textTheme.bodyMedium?.copyWith(fontSize: 14))),
          ],
        ),
      );
}
