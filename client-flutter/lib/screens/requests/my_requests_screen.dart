import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../models/service_request.dart';
import '../../providers/data_providers.dart';
import '../../theme/app_theme.dart';
import '../../utils/constants.dart';
import '../../utils/dinh_dang.dart';
import '../../widgets/cards.dart';
import '../../widgets/chung.dart';
import 'create_request_screen.dart';
import 'request_detail_screen.dart';

enum _Loc { dangChay, hoanTat, daHuy, tatCa }

// Đơn của tôi: người dùng mở tab này chủ yếu để xem đơn đang chạy → mặc định lọc "Đang chạy",
// việc đang làm lên đầu; đơn cũ xếp mới nhất trước.
class MyRequestsScreen extends StatefulWidget {
  final bool embedded;
  const MyRequestsScreen({super.key, this.embedded = false});
  @override
  State<MyRequestsScreen> createState() => _MyRequestsScreenState();
}

class _MyRequestsScreenState extends State<MyRequestsScreen> {
  _Loc _loc = _Loc.dangChay;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      final rp = context.read<RequestProvider>();
      if (rp.requests.isEmpty && !rp.loading) rp.load();
    });
  }

  bool _khop(_Loc loc, ServiceRequest r) {
    switch (loc) {
      case _Loc.dangChay:
        return TrangThaiDon.dangChay(r.trangThai);
      case _Loc.hoanTat:
        return r.trangThai == AppConstants.stHoanTat;
      case _Loc.daHuy:
        return r.trangThai == AppConstants.stHuy;
      case _Loc.tatCa:
        return true;
    }
  }

  @override
  Widget build(BuildContext context) {
    final rp = context.watch<RequestProvider>();
    final list = rp.requests.where((r) => _khop(_loc, r)).toList()
      ..sort((a, b) {
        final p = TrangThaiDon.uuTien(a.trangThai).compareTo(TrangThaiDon.uuTien(b.trangThai));
        if (_loc != _Loc.tatCa && p != 0) return p;
        return b.id.compareTo(a.id);
      });
    int dem(_Loc l) => rp.requests.where((r) => _khop(l, r)).length;

    return Scaffold(
      appBar: AppBar(title: const Text('Đơn của tôi'), automaticallyImplyLeading: !widget.embedded),
      body: Column(
        children: [
          SizedBox(
            height: 52,
            child: ListView(
              scrollDirection: Axis.horizontal,
              padding: const EdgeInsets.fromLTRB(16, 4, 16, 4),
              children: [
                _chip('Đang chạy', _Loc.dangChay, dem(_Loc.dangChay)),
                _chip('Hoàn tất', _Loc.hoanTat, dem(_Loc.hoanTat)),
                _chip('Đã hủy', _Loc.daHuy, dem(_Loc.daHuy)),
                _chip('Tất cả', _Loc.tatCa, rp.requests.length),
              ],
            ),
          ),
          Expanded(child: _body(rp, list)),
        ],
      ),
    );
  }

  Widget _body(RequestProvider rp, List<ServiceRequest> list) {
    if (rp.loading && rp.requests.isEmpty) return const SkeletonList();
    if (rp.error != null && rp.requests.isEmpty) return ErrorState(onRetry: rp.load);
    final Widget noiDung;
    if (list.isEmpty) {
      noiDung = ListView(
        // vẫn cuộn được để kéo xuống tải lại
        children: [
          const SizedBox(height: 40),
          _loc == _Loc.dangChay
              ? EmptyState(
                  icon: Icons.receipt_long_outlined,
                  title: 'Không có đơn đang chạy',
                  subtitle: 'Cần sửa gì trong nhà? Đặt thợ chỉ mất một phút.',
                  actionLabel: 'Đặt thợ',
                  onAction: () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => const CreateRequestScreen())),
                )
              : const EmptyState(icon: Icons.receipt_long_outlined, title: 'Chưa có đơn nào ở mục này'),
        ],
      );
    } else {
      noiDung = ListView.separated(
        padding: const EdgeInsets.fromLTRB(16, 8, 16, 24),
        itemCount: list.length,
        separatorBuilder: (_, __) => const SizedBox(height: 12),
        itemBuilder: (_, i) => RequestCard(
          request: list[i],
          onTap: () async {
            await Navigator.of(context).push(MaterialPageRoute(builder: (_) => RequestDetailScreen(requestId: list[i].id)));
            // Quay về từ chi tiết (có thể vừa hủy / thanh toán) → tải lại cho đúng trạng thái
            if (mounted) context.read<RequestProvider>().load();
          },
        ),
      );
    }
    return RefreshIndicator(onRefresh: rp.load, child: noiDung);
  }

  Widget _chip(String label, _Loc value, int count) {
    final on = _loc == value;
    return Padding(
      padding: const EdgeInsets.only(right: 8),
      child: ChoiceChip(
        label: Text(count > 0 ? '$label · $count' : label),
        selected: on,
        labelStyle: TextStyle(fontSize: 14, fontWeight: on ? FontWeight.w600 : FontWeight.w500, color: on ? Colors.white : AppTheme.text, fontFeatures: AppTheme.soDeu),
        side: BorderSide(color: on ? AppTheme.primary : AppTheme.border),
        onSelected: (_) => setState(() => _loc = value),
      ),
    );
  }
}
