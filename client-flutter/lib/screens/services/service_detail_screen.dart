import 'package:flutter/material.dart';
import '../../models/service.dart';
import '../../services/api_service.dart';
import '../../theme/app_theme.dart';
import '../../utils/dinh_dang.dart';
import '../../widgets/cards.dart';
import '../../widgets/chung.dart';
import '../requests/create_request_screen.dart';

class ServiceDetailScreen extends StatefulWidget {
  final int serviceId;
  const ServiceDetailScreen({super.key, required this.serviceId});
  @override
  State<ServiceDetailScreen> createState() => _ServiceDetailScreenState();
}

class _ServiceDetailScreenState extends State<ServiceDetailScreen> {
  late Future<Service> _future;
  @override
  void initState() {
    super.initState();
    _future = ApiService.serviceDetail(widget.serviceId);
  }

  @override
  Widget build(BuildContext context) {
    return FutureBuilder<Service>(
      future: _future,
      builder: (context, snap) {
        if (snap.connectionState != ConnectionState.done) {
          return Scaffold(appBar: AppBar(), body: const LoadingView());
        }
        if (snap.hasError || !snap.hasData) {
          return Scaffold(
            appBar: AppBar(),
            body: ErrorState(onRetry: () => setState(() => _future = ApiService.serviceDetail(widget.serviceId))),
          );
        }
        final s = snap.data!;
        final tt = Theme.of(context).textTheme;
        return Scaffold(
          appBar: AppBar(),
          body: ListView(
            padding: const EdgeInsets.fromLTRB(16, 0, 16, 24),
            children: [
              // Ảnh lớn của dịch vụ (ảnh riêng, hoặc ảnh có sẵn của danh mục)
              AspectRatio(
                aspectRatio: 16 / 9,
                child: AnhDichVu(anhUrl: s.anhUrl, tenDanhMuc: s.danhMucTen, radius: AppTheme.radius),
              ),
              const SizedBox(height: 16),
              Text(s.ten, style: tt.headlineMedium),
              const SizedBox(height: 6),
              Row(
                children: [
                  Icon(iconDanhMuc(s.danhMucTen ?? ''), size: 18, color: AppTheme.primary),
                  const SizedBox(width: 6),
                  Text([if (s.danhMucTen != null) s.danhMucTen!, 'tính theo ${s.donVi}'].join(' · '), style: tt.bodyMedium),
                ],
              ),
              if ((s.moTa ?? '').isNotEmpty) ...[
                const SizedBox(height: 14),
                Text(s.moTa!, style: tt.bodyLarge),
              ],
              const SizedBox(height: 22),
              _KhoangGia(s: s),
              const SectionHeader('Đặt thợ thế nào', padding: EdgeInsets.fromLTRB(0, 26, 0, 10)),
              const NhomDong(children: [
                _Buoc(1, 'Gửi yêu cầu', 'Mô tả chỗ hỏng, địa chỉ và giờ bạn tiện.'),
                _Buoc(2, 'Thợ nhận việc và báo giá', 'Thợ đúng nghề, cùng khu vực nhận đơn rồi báo giá tại nhà.'),
                _Buoc(3, 'Xong việc mới trả tiền', 'Thanh toán tiền mặt hoặc chuyển khoản, rồi đánh giá thợ.'),
              ]),
            ],
          ),
          bottomNavigationBar: BottomActionBar(children: [
            NutChinh(
              label: 'Đặt dịch vụ này',
              onPressed: () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => CreateRequestScreen(prefillServiceId: s.id))),
            ),
          ]),
        );
      },
    );
  }
}

// Khoảng giá: giá sàn — giá trần trên một thanh, kèm câu giải thích giá trần
class _KhoangGia extends StatelessWidget {
  final Service s;
  const _KhoangGia({required this.s});
  @override
  Widget build(BuildContext context) {
    final tt = Theme.of(context).textTheme;
    Widget moc(String nhan, int gia, CrossAxisAlignment a) => Column(
          crossAxisAlignment: a,
          children: [
            Text(DinhDang.tien(gia), style: const TextStyle(fontSize: 20, fontWeight: FontWeight.w700, color: AppTheme.text, fontFeatures: AppTheme.soDeu)),
            const SizedBox(height: 2),
            Text(nhan, style: tt.bodySmall),
          ],
        );
    return Container(
      padding: const EdgeInsets.fromLTRB(16, 16, 16, 14),
      decoration: BoxDecoration(color: AppTheme.surface, borderRadius: BorderRadius.circular(AppTheme.radius), border: Border.all(color: AppTheme.border)),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Text('Khoảng giá / ${s.donVi}', style: tt.titleSmall),
          const SizedBox(height: 12),
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [moc('Giá sàn', s.giaSan, CrossAxisAlignment.start), moc('Giá trần', s.giaTran, CrossAxisAlignment.end)],
          ),
          const SizedBox(height: 12),
          Row(
            children: [
              _cham(),
              Expanded(child: Container(height: 4, color: AppTheme.primary)),
              _cham(),
            ],
          ),
          const SizedBox(height: 14),
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Icon(Icons.verified_user_outlined, size: 18, color: AppTheme.primary),
              const SizedBox(width: 8),
              Expanded(
                child: Text(
                  'Thợ xem tận nơi rồi báo giá. Dòng nào cao hơn giá trần, quản trị sẽ kiểm tra trước khi bạn trả tiền.',
                  style: tt.bodyMedium,
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }

  Widget _cham() => Container(width: 12, height: 12, decoration: BoxDecoration(color: AppTheme.surface, shape: BoxShape.circle, border: Border.all(color: AppTheme.primary, width: 3)));
}

class _Buoc extends StatelessWidget {
  final int so;
  final String tieuDe;
  final String moTa;
  const _Buoc(this.so, this.tieuDe, this.moTa);
  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.fromLTRB(16, 14, 16, 14),
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Container(
              width: 28,
              height: 28,
              alignment: Alignment.center,
              decoration: const BoxDecoration(color: AppTheme.primarySoft, shape: BoxShape.circle),
              child: Text('$so', style: const TextStyle(color: AppTheme.primaryDark, fontWeight: FontWeight.w700)),
            ),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(tieuDe, style: Theme.of(context).textTheme.titleMedium?.copyWith(fontSize: 15)),
                  const SizedBox(height: 2),
                  Text(moTa, style: Theme.of(context).textTheme.bodyMedium),
                ],
              ),
            ),
          ],
        ),
      );
}
