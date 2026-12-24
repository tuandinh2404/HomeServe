import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:provider/provider.dart';
import '../../models/service_request.dart';
import '../../providers/auth_provider.dart';
import '../../providers/data_providers.dart';
import '../../theme/app_theme.dart';
import '../../utils/constants.dart';
import '../../utils/dinh_dang.dart';
import '../../widgets/cards.dart';
import '../../widgets/chung.dart';
import '../../widgets/phieu.dart';
import '../services/service_list_screen.dart';
import '../services/service_detail_screen.dart';
import '../requests/my_requests_screen.dart';
import '../requests/create_request_screen.dart';
import '../requests/request_detail_screen.dart';
import '../profile/profile_screen.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});
  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  int _tab = 0;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      context.read<ServiceProvider>().loadCategories();
      context.read<ServiceProvider>().loadServices();
      context.read<RequestProvider>().load();
    });
  }

  @override
  Widget build(BuildContext context) {
    // Số đơn còn đang chạy → chấm đỏ trên tab "Đơn"
    final dangChay = context.watch<RequestProvider>().requests.where((r) => TrangThaiDon.dangChay(r.trangThai)).length;
    final pages = [
      _HomeTab(onMoTab: (i) => setState(() => _tab = i)),
      const MyRequestsScreen(embedded: true),
      const ProfileScreen(embedded: true),
    ];
    return Scaffold(
      body: IndexedStack(index: _tab, children: pages),
      bottomNavigationBar: DecoratedBox(
        decoration: const BoxDecoration(border: Border(top: BorderSide(color: AppTheme.border))),
        child: NavigationBar(
          selectedIndex: _tab,
          onDestinationSelected: (i) => setState(() => _tab = i),
          destinations: [
            const NavigationDestination(icon: Icon(Icons.home_outlined), selectedIcon: Icon(Icons.home_rounded), label: 'Trang chủ'),
            NavigationDestination(
              icon: Badge(
                  isLabelVisible: dangChay > 0, label: Text('$dangChay'), backgroundColor: AppTheme.danger, child: const Icon(Icons.receipt_long_outlined)),
              selectedIcon: Badge(
                  isLabelVisible: dangChay > 0, label: Text('$dangChay'), backgroundColor: AppTheme.danger, child: const Icon(Icons.receipt_long_rounded)),
              label: 'Đơn của tôi',
            ),
            const NavigationDestination(icon: Icon(Icons.person_outline_rounded), selectedIcon: Icon(Icons.person_rounded), label: 'Tài khoản'),
          ],
        ),
      ),
      floatingActionButton: _tab == 0
          ? FloatingActionButton.extended(
              onPressed: () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => const CreateRequestScreen())),
              icon: const Icon(Icons.add_rounded),
              label: const Text('Đặt thợ'),
            )
          : null,
    );
  }
}

class _HomeTab extends StatelessWidget {
  final ValueChanged<int> onMoTab;
  const _HomeTab({required this.onMoTab});

  Future<void> _taiLai(BuildContext context) async {
    final sp = context.read<ServiceProvider>();
    final rp = context.read<RequestProvider>();
    await Future.wait([sp.loadCategories(), sp.loadServices(), rp.load()]);
  }

  @override
  Widget build(BuildContext context) {
    final sp = context.watch<ServiceProvider>();
    final rp = context.watch<RequestProvider>();
    final auth = context.watch<AuthProvider>();

    // Đơn đang chạy, việc đang làm lên đầu
    final dangChay = rp.requests.where((r) => TrangThaiDon.dangChay(r.trangThai)).toList()
      ..sort((a, b) => TrangThaiDon.uuTien(a.trangThai).compareTo(TrangThaiDon.uuTien(b.trangThai)));

    return AnnotatedRegion<SystemUiOverlayStyle>(
      value: SystemUiOverlayStyle.light,
      child: RefreshIndicator(
        onRefresh: () => _taiLai(context),
        child: CustomScrollView(
          slivers: [
            SliverToBoxAdapter(child: _Header(ten: auth.user?.hoTen ?? '', onAvatar: () => onMoTab(2))),
            if (dangChay.isNotEmpty) ...[
              SliverToBoxAdapter(
                child: SectionHeader(
                  dangChay.length > 1 ? 'Đơn đang chạy · ${dangChay.length}' : 'Đơn đang chạy',
                  action: 'Xem tất cả',
                  onAction: () => onMoTab(1),
                ),
              ),
              SliverToBoxAdapter(
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 16),
                  child: _DonDangChay(r: dangChay.first),
                ),
              ),
            ],
            const SliverToBoxAdapter(child: SectionHeader('Bạn cần sửa gì?')),
            if (sp.categories.isEmpty && sp.error != null)
              SliverToBoxAdapter(child: ErrorState(message: 'Máy chủ có thể đang khởi động, thử lại sau vài giây.', onRetry: () => _taiLai(context)))
            else
              SliverPadding(
                padding: const EdgeInsets.symmetric(horizontal: 16),
                sliver: SliverGrid(
                  // Cao = ảnh + phần chữ theo cỡ chữ máy: tên 2 dòng (Máy giặt - Tủ lạnh) vẫn vừa khi phóng to chữ
                  gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
                    crossAxisCount: 3,
                    mainAxisSpacing: 10,
                    crossAxisSpacing: 10,
                    mainAxisExtent: CategoryTile.caoAnh + 18 + MediaQuery.textScalerOf(context).scale(54),
                  ),
                  delegate: SliverChildBuilderDelegate(
                    (_, i) {
                      if (sp.categories.isEmpty) return const _OCho();
                      final c = sp.categories[i];
                      return CategoryTile(
                        category: c,
                        onTap: () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => ServiceListScreen(category: c))),
                      );
                    },
                    childCount: sp.categories.isEmpty ? 6 : sp.categories.length,
                  ),
                ),
              ),
            if (sp.services.isNotEmpty) ...[
              SliverToBoxAdapter(
                child: SectionHeader(
                  'Dịch vụ hay đặt',
                  action: 'Xem tất cả',
                  onAction: () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => const ServiceListScreen())),
                ),
              ),
              SliverPadding(
                padding: const EdgeInsets.symmetric(horizontal: 16),
                sliver: SliverToBoxAdapter(
                  child: NhomDong(
                    children: [
                      for (final s in sp.services.take(5))
                        ServiceRow(
                          service: s,
                          tenDanhMuc: sp.categories.where((c) => c.id == s.danhMucId).firstOrNull?.ten,
                          onTap: () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => ServiceDetailScreen(serviceId: s.id))),
                        ),
                    ],
                  ),
                ),
              ),
            ],
            const SliverToBoxAdapter(child: SizedBox(height: 96)), // chừa chỗ cho nút "Đặt thợ"
          ],
        ),
      ),
    );
  }
}

// Dải đầu trang màu mực: lời chào + ô tìm kiếm. Bấm ô tìm → mở màn danh sách có ô tìm sẵn.
class _Header extends StatelessWidget {
  final String ten;
  final VoidCallback onAvatar;
  const _Header({required this.ten, required this.onAvatar});

  @override
  Widget build(BuildContext context) {
    final top = MediaQuery.paddingOf(context).top;
    final goi = ten.trim().isEmpty ? '' : ten.trim().split(RegExp(r'\s+')).last;
    return Container(
      color: AppTheme.primary,
      padding: EdgeInsets.fromLTRB(16, top + 14, 16, 18),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(goi.isEmpty ? 'Xin chào' : 'Chào $goi', style: const TextStyle(color: Color(0xFFC9D4F2), fontSize: 15)),
                    const SizedBox(height: 4),
                    const Text('Nhà bạn hôm nay\ncần sửa gì?',
                        style: TextStyle(color: Colors.white, fontSize: 25, fontWeight: FontWeight.w700, height: 1.2, letterSpacing: -0.3)),
                  ],
                ),
              ),
              Semantics(
                button: true,
                label: 'Tài khoản',
                child: GestureDetector(
                  onTap: onAvatar,
                  child: Container(
                    width: 44,
                    height: 44,
                    alignment: Alignment.center,
                    decoration: BoxDecoration(
                        color: Colors.white.withValues(alpha: 0.14), shape: BoxShape.circle, border: Border.all(color: Colors.white.withValues(alpha: 0.28))),
                    child:
                        Text(DinhDang.chuCai(ten.isEmpty ? '?' : ten), style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w700, fontSize: 18)),
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 18),
          Material(
            color: Colors.white,
            borderRadius: BorderRadius.circular(AppTheme.radius),
            child: InkWell(
              borderRadius: BorderRadius.circular(AppTheme.radius),
              onTap: () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => const ServiceListScreen(timKiem: true))),
              child: const SizedBox(
                height: 52,
                child: Row(
                  children: [
                    SizedBox(width: 14),
                    Icon(Icons.search_rounded, color: AppTheme.muted),
                    SizedBox(width: 10),
                    Expanded(
                        child: Text('Tìm dịch vụ: thay ổ cắm, thông cống…',
                            maxLines: 1, overflow: TextOverflow.ellipsis, style: TextStyle(color: AppTheme.muted, fontSize: 15))),
                    SizedBox(width: 14),
                  ],
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}

// Thẻ đơn đang chạy: phiếu thu gọn + vạch tiến trình + câu nói rõ đơn đang ở đâu
class _DonDangChay extends StatelessWidget {
  final ServiceRequest r;
  const _DonDangChay({required this.r});

  String _cau() {
    switch (r.trangThai) {
      case AppConstants.stDaNhan:
        return r.thoiGianMongMuon != null ? 'Thợ đã nhận việc · hẹn ${DinhDang.gioIso(r.thoiGianMongMuon)}' : 'Thợ đã nhận việc';
      case AppConstants.stDangLam:
        return 'Thợ đang sửa · thanh toán khi xong việc';
      default:
        return 'Đang tìm thợ đúng nghề, gần bạn';
    }
  }

  @override
  Widget build(BuildContext context) {
    return Phieu(
      onTap: () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => RequestDetailScreen(requestId: r.id))),
      tren: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text(r.tenDichVu ?? 'Yêu cầu', style: Theme.of(context).textTheme.titleMedium, maxLines: 1, overflow: TextOverflow.ellipsis),
              ),
              StatusChip(status: r.trangThai, compact: true),
            ],
          ),
          const SizedBox(height: 2),
          Text(DinhDang.soPhieu(r.id), style: Theme.of(context).textTheme.bodySmall?.copyWith(fontFeatures: AppTheme.soDeu)),
          const SizedBox(height: 12),
          TienTrinhNgang(trangThai: r.trangThai),
          const SizedBox(height: 10),
          Text(_cau(), style: Theme.of(context).textTheme.bodyMedium?.copyWith(color: AppTheme.text)),
        ],
      ),
    );
  }
}

class _OCho extends StatelessWidget {
  const _OCho();
  @override
  Widget build(BuildContext context) => Container(
        decoration: BoxDecoration(color: AppTheme.surface, borderRadius: BorderRadius.circular(AppTheme.radius), border: Border.all(color: AppTheme.border)),
      );
}
