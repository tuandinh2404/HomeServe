import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../models/service_request.dart';
import '../../providers/data_providers.dart';
import '../../services/api_service.dart';
import '../../theme/app_theme.dart';
import '../../utils/constants.dart';
import '../../utils/dinh_dang.dart';
import '../../widgets/chung.dart';
import '../../widgets/phieu.dart';
import 'payment_screen.dart';
import 'rating_screen.dart';
import 'complaint_screen.dart';

class RequestDetailScreen extends StatefulWidget {
  final int requestId;
  const RequestDetailScreen({super.key, required this.requestId});
  @override
  State<RequestDetailScreen> createState() => _RequestDetailScreenState();
}

class _RequestDetailScreenState extends State<RequestDetailScreen> {
  ServiceRequest? _r;
  String? _error;

  // true trong 5 giây chờ "Hoàn tác": ẩn nút hủy để không bấm 2 lần.
  bool _choHuy = false;

  @override
  void initState() {
    super.initState();
    _load();
  }

  // Tải lại giữ nguyên nội dung đang hiện (không nháy màn chờ), chỉ lần đầu mới có màn chờ
  Future<void> _load() async {
    try {
      final r = await ApiService.requestDetail(widget.requestId);
      if (mounted) setState(() { _r = r; _error = null; });
    } catch (e) {
      if (mounted) setState(() => _error = e.toString());
    }
  }

  // Hủy kiểu "làm trước, cho hoàn tác": chưa gọi server ngay, chờ SnackBar đóng.
  // Bấm "Hoàn tác" → không gửi gì. Hết 5 giây (hoặc SnackBar bị thay) → mới gọi PATCH /huy.
  void _cancel() {
    final messenger = ScaffoldMessenger.of(context);
    final provider = context.read<RequestProvider>();
    setState(() => _choHuy = true);
    messenger
        .showSnackBar(SnackBar(
          content: const Text('Đơn sẽ bị hủy'),
          duration: const Duration(seconds: 5),
          // Flutter 3.47: SnackBar có nút thì mặc định không tự đóng → phải tắt, nếu không đơn không bao giờ bị hủy.
          persist: false,
          action: SnackBarAction(label: 'Hoàn tác', onPressed: () {}),
        ))
        .closed
        .then((reason) async {
      if (reason == SnackBarClosedReason.action) {
        if (mounted) setState(() => _choHuy = false);
        return;
      }
      try {
        await provider.cancel(widget.requestId);
      } catch (e) {
        messenger.showSnackBar(SnackBar(content: Text('$e')));
      }
      if (!mounted) return;
      setState(() => _choHuy = false);
      await _load();
    });
  }

  Future<void> _moi(Widget man) async {
    final ok = await Navigator.of(context).push<bool>(MaterialPageRoute(builder: (_) => man));
    if (ok == true) await _load();
  }

  @override
  Widget build(BuildContext context) {
    final r = _r;
    if (r == null) {
      return Scaffold(
        appBar: AppBar(title: const Text('Chi tiết đơn')),
        body: _error != null
            ? ErrorState(onRetry: () { setState(() => _error = null); _load(); })
            : const SkeletonList(count: 3),
      );
    }
    final tt = Theme.of(context).textTheme;
    return Scaffold(
      appBar: AppBar(title: const Text('Chi tiết đơn')),
      body: RefreshIndicator(
        onRefresh: _load,
        child: ListView(
          padding: const EdgeInsets.fromLTRB(16, 4, 16, 24),
          children: [
            _phieu(r, tt),
            const SectionHeader('Thợ phụ trách', padding: EdgeInsets.fromLTRB(0, 24, 0, 10)),
            _tho(r, tt),
            const SectionHeader('Tiến trình', padding: EdgeInsets.fromLTRB(0, 24, 0, 10)),
            _TienTrinh(r: r),
            if (r.baoGia.isNotEmpty || r.trangThai == AppConstants.stDangLam) ...[
              const SectionHeader('Báo giá của thợ', padding: EdgeInsets.fromLTRB(0, 24, 0, 10)),
              _baoGia(r, tt),
            ],
            if (r.hinhAnh.isNotEmpty) ...[
              const SectionHeader('Ảnh bạn gửi', padding: EdgeInsets.fromLTRB(0, 24, 0, 10)),
              ClipRRect(
                borderRadius: BorderRadius.circular(AppTheme.radius),
                child: AspectRatio(
                  aspectRatio: 4 / 3,
                  child: Image.network(r.hinhAnh.first, fit: BoxFit.cover, errorBuilder: (_, __, ___) => Container(color: AppTheme.surfaceAlt, child: const Icon(Icons.broken_image_outlined, color: AppTheme.muted))),
                ),
              ),
            ],
          ],
        ),
      ),
      bottomNavigationBar: _nutDuoi(r),
    );
  }

  // Phiếu: dịch vụ + số phiếu + trạng thái; cuống phiếu là hẹn giờ, địa chỉ, mô tả. Đơn xong/hủy có con dấu.
  Widget _phieu(ServiceRequest r, TextTheme tt) {
    final coDau = ConDau.coDau(r.trangThai);
    return Phieu(
      dau: coDau ? ConDau(trangThai: r.trangThai, dongDau: true) : null,
      tren: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Expanded(child: Text(r.tenDichVu ?? 'Yêu cầu', style: tt.headlineSmall)),
              if (!coDau) ...[const SizedBox(width: 8), Padding(padding: const EdgeInsets.only(top: 3), child: StatusChip(status: r.trangThai))],
            ],
          ),
          const SizedBox(height: 4),
          Text(
            [DinhDang.soPhieu(r.id), if (r.createdAt != null) 'đặt ${DinhDang.gio(r.createdAt!)}'].join(' · '),
            style: tt.bodySmall?.copyWith(fontFeatures: AppTheme.soDeu),
          ),
        ],
      ),
      duoi: Padding(
        padding: EdgeInsets.only(right: coDau ? 84 : 0),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            if (r.thoiGianMongMuon != null) _dong(Icons.event_outlined, 'Hẹn', DinhDang.gioIso(r.thoiGianMongMuon)),
            _dong(Icons.place_outlined, 'Địa chỉ', DinhDang.diaChi(r.diaChi, r.khuVuc)),
            if (r.moTa.isNotEmpty) _dong(Icons.notes_rounded, 'Mô tả', r.moTa),
          ],
        ),
      ),
    );
  }

  Widget _dong(IconData icon, String nhan, String giaTri) => Padding(
        padding: const EdgeInsets.symmetric(vertical: 5),
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Icon(icon, size: 18, color: AppTheme.muted),
            const SizedBox(width: 10),
            SizedBox(width: 62, child: Text(nhan, style: const TextStyle(fontSize: 14, color: AppTheme.muted, height: 1.4))),
            Expanded(child: Text(giaTri, style: const TextStyle(fontSize: 14.5, color: AppTheme.text, height: 1.4))),
          ],
        ),
      );

  Widget _khung(Widget child, {EdgeInsets padding = const EdgeInsets.all(16)}) => Container(
        padding: padding,
        decoration: BoxDecoration(color: AppTheme.surface, borderRadius: BorderRadius.circular(AppTheme.radius), border: Border.all(color: AppTheme.border)),
        child: child,
      );

  Widget _tho(ServiceRequest r, TextTheme tt) {
    final w = r.tho;
    if (w == null) {
      return _khung(Row(
        children: [
          const Icon(Icons.manage_search_rounded, color: AppTheme.muted, size: 28),
          const SizedBox(width: 14),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(r.trangThai == AppConstants.stHuy ? 'Chưa có thợ' : 'Đang tìm thợ', style: tt.titleMedium),
                const SizedBox(height: 2),
                Text(
                  r.trangThai == AppConstants.stHuy ? 'Đơn đã hủy trước khi có thợ nhận.' : 'Quản trị đang chọn thợ đúng nghề, cùng khu vực với bạn.',
                  style: tt.bodyMedium,
                ),
              ],
            ),
          ),
        ],
      ));
    }
    return _khung(Row(
      children: [
        InitialsAvatar(name: w.hoTen, url: w.anhDaiDien, size: 52),
        const SizedBox(width: 14),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(w.hoTen, style: tt.titleMedium),
              const SizedBox(height: 3),
              Row(
                children: [
                  const Icon(Icons.star_rounded, size: 17, color: AppTheme.star),
                  const SizedBox(width: 3),
                  Text(w.diemTb.toStringAsFixed(1), style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14, color: AppTheme.text)),
                  Text('  ·  ${w.soViecDaLam} việc đã làm', style: tt.bodyMedium?.copyWith(fontSize: 14)),
                ],
              ),
              if (r.thoiGianDuKienToi != null && TrangThaiDon.dangChay(r.trangThai)) ...[
                const SizedBox(height: 3),
                Text('Dự kiến tới ${DinhDang.gioIso(r.thoiGianDuKienToi)}', style: tt.bodyMedium?.copyWith(fontSize: 14, color: AppTheme.primary, fontWeight: FontWeight.w500)),
              ],
            ],
          ),
        ),
      ],
    ));
  }

  // Báo giá: mỗi hạng mục một dòng, số tiền thẳng cột; dòng vượt trần ghi rõ quản trị đã xem hay chưa
  Widget _baoGia(ServiceRequest r, TextTheme tt) {
    if (r.baoGia.isEmpty) {
      return _khung(Text('Thợ chưa gửi báo giá. Báo giá sẽ hiện ở đây trước khi bạn thanh toán.', style: tt.bodyMedium));
    }
    final soDeu = AppTheme.soDeu;
    return _khung(
      padding: const EdgeInsets.fromLTRB(16, 6, 16, 14),
      Column(
        children: [
          for (final b in r.baoGia)
            Padding(
              padding: const EdgeInsets.symmetric(vertical: 10),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(b.hangMuc, style: const TextStyle(fontSize: 15, color: AppTheme.text, fontWeight: FontWeight.w500)),
                        const SizedBox(height: 2),
                        Text('${b.soLuong} × ${DinhDang.tien(b.donGia)}', style: tt.bodySmall?.copyWith(fontFeatures: soDeu)),
                        if (b.vuotTran) ...[
                          const SizedBox(height: 6),
                          Container(
                            padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                            decoration: BoxDecoration(color: AppTheme.dangerSoft, borderRadius: BorderRadius.circular(6)),
                            child: Text(
                              b.daXemXet ? 'Vượt giá trần · quản trị đã xem' : 'Vượt giá trần · chờ quản trị xem',
                              style: const TextStyle(color: AppTheme.danger, fontSize: 12.5, fontWeight: FontWeight.w600),
                            ),
                          ),
                        ],
                      ],
                    ),
                  ),
                  const SizedBox(width: 12),
                  Text(DinhDang.tien(b.thanhTien),
                      style: TextStyle(fontSize: 15, fontWeight: FontWeight.w600, fontFeatures: soDeu, color: b.vuotTran ? AppTheme.danger : AppTheme.text)),
                ],
              ),
            ),
          const DuongXe(nen: AppTheme.surface),
          const SizedBox(height: 8),
          Row(
            children: [
              Text('Tổng cộng', style: tt.titleMedium),
              const Spacer(),
              Text(DinhDang.tien(r.tongBaoGia), style: TextStyle(fontSize: 20, fontWeight: FontWeight.w700, color: AppTheme.text, fontFeatures: soDeu)),
            ],
          ),
        ],
      ),
    );
  }

  // Nút dưới đáy theo trạng thái: chờ/đã nhận → hủy; đang làm → thanh toán; xong → đánh giá. Khiếu nại là nút phụ.
  Widget? _nutDuoi(ServiceRequest r) {
    final s = r.trangThai;
    final coKhieuNai = s == AppConstants.stDaNhan || s == AppConstants.stDangLam || s == AppConstants.stHoanTat;
    final nut = <Widget>[];
    if (s == AppConstants.stDangLam) {
      nut.add(NutChinh(
        icon: Icons.payments_outlined,
        label: r.tongBaoGia > 0 ? 'Thanh toán ${DinhDang.tien(r.tongBaoGia)}' : 'Thanh toán',
        onPressed: () => _moi(PaymentScreen(requestId: r.id, tongTien: r.tongBaoGia)),
      ));
    } else if (s == AppConstants.stHoanTat) {
      nut.add(NutChinh(
        icon: Icons.star_outline_rounded,
        label: 'Đánh giá thợ',
        onPressed: () => _moi(RatingScreen(requestId: r.id, workerId: r.tho?.id ?? 0, tenTho: r.tho?.hoTen)),
      ));
    } else if ((s == AppConstants.stChoNhan || s == AppConstants.stDaNhan) && !_choHuy) {
      nut.add(OutlinedButton(
        onPressed: _cancel,
        style: OutlinedButton.styleFrom(foregroundColor: AppTheme.danger),
        child: const Text('Hủy đơn'),
      ));
    }
    if (coKhieuNai) {
      nut.add(TextButton.icon(
        onPressed: () => _moi(ComplaintScreen(requestId: r.id)),
        icon: const Icon(Icons.flag_outlined, size: 19),
        label: const Text('Gửi khiếu nại'),
        style: TextButton.styleFrom(foregroundColor: AppTheme.text2),
      ));
    }
    if (nut.isEmpty) return null;
    return BottomActionBar(children: [
      for (var i = 0; i < nut.length; i++) ...[if (i > 0) const SizedBox(height: 4), nut[i]],
    ]);
  }
}

// Tiến trình dọc 4 bước, giống theo dõi bưu kiện: bước xong tô kín, bước hiện tại có vòng màu trạng thái.
class _TienTrinh extends StatelessWidget {
  final ServiceRequest r;
  const _TienTrinh({required this.r});

  @override
  Widget build(BuildContext context) {
    final tt = Theme.of(context).textTheme;
    if (r.trangThai == AppConstants.stHuy) {
      return Container(
        padding: const EdgeInsets.all(16),
        decoration: BoxDecoration(color: AppTheme.dangerSoft, borderRadius: BorderRadius.circular(AppTheme.radius)),
        child: Row(children: [
          const Icon(Icons.block_rounded, color: AppTheme.danger),
          const SizedBox(width: 12),
          Expanded(child: Text('Đơn đã hủy, không tính phí.', style: tt.bodyLarge?.copyWith(color: AppTheme.danger, fontWeight: FontWeight.w500))),
        ]),
      );
    }
    const buoc = [AppConstants.stChoNhan, AppConstants.stDaNhan, AppConstants.stDangLam, AppConstants.stHoanTat];
    final idx = buoc.indexOf(r.trangThai);
    final mauHienTai = TrangThaiDon.of(r.trangThai).mau;
    final items = [
      ('Đã gửi yêu cầu', r.createdAt != null ? DinhDang.gio(r.createdAt!) : null),
      ('Thợ nhận việc', r.tho?.hoTen),
      ('Thợ đang sửa', r.baoGia.isNotEmpty ? 'Báo giá ${r.baoGia.length} hạng mục' : null),
      ('Hoàn tất & thanh toán', r.trangThai == AppConstants.stHoanTat && r.tongBaoGia > 0 ? 'Đã trả ${DinhDang.tien(r.tongBaoGia)}' : null),
    ];
    return Container(
      padding: const EdgeInsets.fromLTRB(16, 16, 16, 6),
      decoration: BoxDecoration(color: AppTheme.surface, borderRadius: BorderRadius.circular(AppTheme.radius), border: Border.all(color: AppTheme.border)),
      child: Column(
        children: [
          for (var i = 0; i < items.length; i++)
            IntrinsicHeight(
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  SizedBox(
                    width: 22,
                    child: Column(
                      children: [
                        _cham(i < idx || (i == idx && i == buoc.length - 1), i == idx, mauHienTai),
                        if (i < items.length - 1)
                          Expanded(child: Container(width: 2, margin: const EdgeInsets.symmetric(vertical: 3), color: i < idx ? AppTheme.primary : AppTheme.border)),
                      ],
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Padding(
                      padding: const EdgeInsets.only(bottom: 14),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(items[i].$1,
                              style: TextStyle(
                                fontSize: 15,
                                height: 1.35,
                                fontWeight: i == idx ? FontWeight.w700 : FontWeight.w500,
                                color: i <= idx ? AppTheme.text : AppTheme.muted,
                              )),
                          if (items[i].$2 != null && i <= idx) Text(items[i].$2!, style: tt.bodySmall?.copyWith(fontFeatures: AppTheme.soDeu)),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
            ),
        ],
      ),
    );
  }

  // xong = chấm kín có dấu tích; hiện tại = vòng màu trạng thái; chưa tới = vòng xám
  Widget _cham(bool xong, bool hienTai, Color mau) {
    if (xong) {
      return Container(
        width: 22,
        height: 22,
        decoration: const BoxDecoration(color: AppTheme.primary, shape: BoxShape.circle),
        child: const Icon(Icons.check_rounded, size: 15, color: Colors.white),
      );
    }
    return Container(
      width: 22,
      height: 22,
      padding: const EdgeInsets.all(5),
      decoration: BoxDecoration(shape: BoxShape.circle, border: Border.all(color: hienTai ? mau : AppTheme.border, width: 2)),
      child: hienTai ? Container(decoration: BoxDecoration(color: mau, shape: BoxShape.circle)) : null,
    );
  }
}
