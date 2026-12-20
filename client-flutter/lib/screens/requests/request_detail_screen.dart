import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';
import '../../models/service_request.dart';
import '../../providers/data_providers.dart';
import '../../services/api_service.dart';
import '../../theme/app_theme.dart';
import '../../utils/constants.dart';
import '../../widgets/status_chip.dart';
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
  bool _loading = true;
  String? _error;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() { _loading = true; _error = null; });
    try {
      _r = await ApiService.requestDetail(widget.requestId);
    } catch (e) {
      _error = e.toString();
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }


  // true trong 5 giây chờ "Hoàn tác": ẩn nút hủy để không bấm 2 lần.
  bool _choHuy = false;

  // Hủy kiểu "làm trước, cho hoàn tác": chưa gọi server ngay, chờ SnackBar đóng.
  // Bấm "Hoàn tác" → không gửi gì. Hết 5 giây (hoặc SnackBar bị thay) → mới gọi PATCH /huy.
  void _cancel() {
    final messenger = ScaffoldMessenger.of(context);
    final provider = context.read<RequestProvider>();
    setState(() => _choHuy = true);
    messenger
        .showSnackBar(SnackBar(
          content: const Text('Đã hủy yêu cầu'),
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

  // "2026-12-21T06:22:57Z" → "21/12/2026 13:22" (giờ máy). Chuỗi lạ thì để nguyên.
  String _gio(String iso) {
    final t = DateTime.tryParse(iso);
    return t == null ? iso : DateFormat('dd/MM/yyyy HH:mm').format(t.toLocal());
  }

  @override
  Widget build(BuildContext context) {
    if (_loading) return const Scaffold(body: Center(child: CircularProgressIndicator()));
    if (_error != null || _r == null) return Scaffold(appBar: AppBar(), body: Center(child: Text(_error ?? 'Lỗi')));
    final r = _r!;
    return Scaffold(
      backgroundColor: AppTheme.bg,
      appBar: AppBar(backgroundColor: AppTheme.bg, foregroundColor: AppTheme.text, elevation: 0, title: Text('Yêu cầu #${r.id}')),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(20),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Container(
              padding: const EdgeInsets.all(18),
              decoration: BoxDecoration(color: AppTheme.surface, borderRadius: BorderRadius.circular(AppTheme.radius), boxShadow: [AppTheme.cardShadow]),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Expanded(child: Text(r.tenDichVu ?? 'Dịch vụ', style: Theme.of(context).textTheme.titleLarge)),
                      StatusChip(status: r.trangThai),
                    ],
                  ),
                  const SizedBox(height: 6),
                  Text('Mã đơn #${r.id}', style: Theme.of(context).textTheme.bodySmall),
                  const SizedBox(height: 14),
                  _infoRow(Icons.description_outlined, 'Mô tả', r.moTa),
                  _infoRow(Icons.location_on_outlined, 'Địa chỉ', r.diaChi),
                  _infoRow(Icons.map_outlined, 'Khu vực', r.khuVuc),
                  if (r.thoiGianMongMuon != null) _infoRow(Icons.schedule_rounded, 'Thời gian mong muốn', _gio(r.thoiGianMongMuon!)),
                  if (r.thoiGianDuKienToi != null) _infoRow(Icons.access_time_rounded, 'Thợ dự kiến tới', _gio(r.thoiGianDuKienToi!)),
                ],
              ),
            ),
            if (r.tho != null) ...[
              const SizedBox(height: 16),
              _workerCard(r.tho!, thoiGianDuKienToi: r.thoiGianDuKienToi == null ? null : _gio(r.thoiGianDuKienToi!)),
            ],
            if (r.baoGia.isNotEmpty) ...[
              const SizedBox(height: 16),
              _quoteCard(r),
            ],
            const SizedBox(height: 16),
            _timeline(r.trangThai),
            const SizedBox(height: 20),
            if (!_choHuy && (r.trangThai == 'CHO_NHAN' || r.trangThai == 'DA_NHAN')) ...[
              OutlinedButton(
                onPressed: _cancel,
                style: OutlinedButton.styleFrom(foregroundColor: AppTheme.danger, side: const BorderSide(color: AppTheme.danger)),
                child: const Text('Hủy yêu cầu'),
              ),
            ],
            // Server chỉ cho thanh toán khi thợ đã bắt đầu làm (DANG_LAM); DA_NHAN sẽ bị 409.
            if (r.trangThai == 'DANG_LAM') ...[
              const SizedBox(height: 10),
              ElevatedButton.icon(
                onPressed: () async {
                  final ok = await Navigator.of(context).push<bool>(
                    MaterialPageRoute(builder: (_) => PaymentScreen(requestId: r.id, tongTien: r.tongBaoGia)),
                  );
                  if (ok == true) await _load();
                },
                icon: const Icon(Icons.payments_rounded),
                label: const Text('Xác nhận hoàn tất & thanh toán'),
              ),
            ],
            if (r.trangThai == 'HOAN_TAT') ...[
              const SizedBox(height: 10),
              ElevatedButton.icon(
                onPressed: () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => RatingScreen(requestId: r.id, workerId: r.tho?.id ?? 0))),
                icon: const Icon(Icons.star_rounded),
                label: const Text('Đánh giá thợ'),
              ),
            ],
            // Server chỉ nhận khiếu nại khi đơn đã có thợ nhận → mở từ DA_NHAN trở đi (trước đây chỉ HOAN_TAT).
            if (r.trangThai == 'DA_NHAN' || r.trangThai == 'DANG_LAM' || r.trangThai == 'HOAN_TAT') ...[
              const SizedBox(height: 10),
              OutlinedButton.icon(
                onPressed: () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => ComplaintScreen(requestId: r.id))),
                icon: const Icon(Icons.report_problem_outlined),
                label: const Text('Gửi khiếu nại'),
              ),
            ],
          ],
        ),
      ),
    );
  }

  Widget _infoRow(IconData icon, String k, String v) => Padding(
        padding: const EdgeInsets.only(bottom: 10),
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Icon(icon, size: 18, color: AppTheme.muted),
            const SizedBox(width: 10),
            SizedBox(width: 120, child: Text(k, style: const TextStyle(color: AppTheme.muted, fontSize: 13))),
            Expanded(child: Text(v, style: const TextStyle(fontWeight: FontWeight.w500, fontSize: 14))),
          ],
        ),
      );

  // Báo giá thợ gửi: từng hạng mục + tổng. Dòng vượt giá trần có nhãn đỏ để khách biết mà khiếu nại.
  Widget _quoteCard(ServiceRequest r) {
    final fmt = NumberFormat('#,##0', 'vi_VN');
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(color: AppTheme.surface, borderRadius: BorderRadius.circular(AppTheme.radius), boxShadow: [AppTheme.cardShadow]),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text('Báo giá', style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700, color: AppTheme.text)),
          const SizedBox(height: 12),
          for (final b in r.baoGia)
            Padding(
              padding: const EdgeInsets.only(bottom: 10),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(b.hangMuc, style: const TextStyle(fontWeight: FontWeight.w500, fontSize: 14)),
                        Text('${b.soLuong} × ${fmt.format(b.donGia)} đ', style: Theme.of(context).textTheme.bodySmall),
                        if (b.vuotTran)
                          const Text('Vượt trần', style: TextStyle(color: AppTheme.danger, fontSize: 12, fontWeight: FontWeight.w600)),
                      ],
                    ),
                  ),
                  Text('${fmt.format(b.thanhTien)} đ', style: const TextStyle(fontWeight: FontWeight.w600)),
                ],
              ),
            ),
          const Divider(height: 12),
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              const Text('Tổng', style: TextStyle(fontWeight: FontWeight.w600)),
              Text('${fmt.format(r.tongBaoGia)} đ', style: const TextStyle(fontWeight: FontWeight.w700, color: AppTheme.primary)),
            ],
          ),
        ],
      ),
    );
  }

  Widget _workerCard(WorkerSummary w, {String? thoiGianDuKienToi}) {
    final hasAvatar = w.anhDaiDien != null && w.anhDaiDien!.isNotEmpty;
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(color: AppTheme.surface, borderRadius: BorderRadius.circular(AppTheme.radius), boxShadow: [AppTheme.cardShadow]),
      child: Row(
        children: [
          ClipRRect(
            borderRadius: BorderRadius.circular(14),
            child: Container(
              width: 52,
              height: 52,
              color: AppTheme.primary.withValues(alpha: 0.1),
              child: hasAvatar
                  ? Image.network(
                      w.anhDaiDien!,
                      fit: BoxFit.cover,
                      errorBuilder: (_, __, ___) => const Icon(Icons.person_rounded, color: AppTheme.primary, size: 28),
                    )
                  : const Icon(Icons.person_rounded, color: AppTheme.primary, size: 28),
            ),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(w.hoTen, style: Theme.of(context).textTheme.titleMedium),
                const SizedBox(height: 2),
                Row(
                  children: [
                    const Icon(Icons.star_rounded, size: 14, color: AppTheme.accent),
                    const SizedBox(width: 2),
                    Text(w.diemTb.toStringAsFixed(1), style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13)),
                    const SizedBox(width: 8),
                    Text('${w.soViecDaLam} việc đã làm', style: Theme.of(context).textTheme.bodySmall),
                  ],
                ),
                if (thoiGianDuKienToi != null && thoiGianDuKienToi.isNotEmpty)
                  Padding(
                    padding: const EdgeInsets.only(top: 4),
                    child: Row(
                      children: [
                        const Icon(Icons.schedule_rounded, size: 13, color: AppTheme.muted),
                        const SizedBox(width: 4),
                        Text('Dự kiến tới: $thoiGianDuKienToi', style: Theme.of(context).textTheme.bodySmall),
                      ],
                    ),
                  ),
                if (w.khuVuc != null) Text(w.khuVuc!, style: Theme.of(context).textTheme.bodySmall),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _timeline(String status) {
    final steps = ['CHO_NHAN', 'DA_NHAN', 'DANG_LAM', 'HOAN_TAT'];
    final idx = status == 'HUY' ? -1 : steps.indexOf(status);
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(color: AppTheme.surface, borderRadius: BorderRadius.circular(AppTheme.radius), boxShadow: [AppTheme.cardShadow]),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text('Tiến trình', style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700, color: AppTheme.text)),
          const SizedBox(height: 14),
          Row(
            children: List.generate(steps.length, (i) {
              final done = idx >= i && status != 'HUY';
              final active = idx == i;
              return Expanded(
                child: Column(
                  children: [
                    Container(
                      height: 6,
                      margin: const EdgeInsets.symmetric(horizontal: 2),
                      decoration: BoxDecoration(
                        gradient: done ? AppTheme.headerGradient : null,
                        color: done ? null : AppTheme.border,
                        borderRadius: BorderRadius.circular(4),
                      ),
                    ),
                    const SizedBox(height: 6),
                    Text(
                      AppConstants.statusLabel(steps[i]),
                      style: TextStyle(fontSize: 10, fontWeight: active ? FontWeight.w700 : FontWeight.w500, color: done ? AppTheme.primary : AppTheme.muted),
                      textAlign: TextAlign.center,
                    ),
                  ],
                ),
              );
            }),
          ),
          if (status == 'HUY')
            Padding(
              padding: const EdgeInsets.only(top: 10),
              child: Row(
                children: const [
                  Icon(Icons.cancel_rounded, size: 16, color: AppTheme.danger),
                  SizedBox(width: 6),
                  Text('Đơn đã bị hủy', style: TextStyle(color: AppTheme.danger, fontWeight: FontWeight.w600, fontSize: 13)),
                ],
              ),
            ),
        ],
      ),
    );
  }
}