import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../models/service.dart';
import '../../providers/data_providers.dart';
import '../../theme/app_theme.dart';
import '../../utils/dinh_dang.dart';
import '../../widgets/cards.dart';
import '../../widgets/chung.dart';
import 'service_detail_screen.dart';

// Danh sách dịch vụ: ô tìm + chip lọc danh mục, lọc ngay trên máy.
// Trước đây màn này gọi loadServices(danhMucId) vào provider dùng chung → về trang chủ thì
// mục "Dịch vụ hay đặt" chỉ còn dịch vụ của danh mục vừa xem. Giờ chỉ đọc, không ghi đè.
class ServiceListScreen extends StatefulWidget {
  final ServiceCategory? category;
  final bool timKiem; // mở từ ô tìm ở trang chủ → con trỏ vào ô tìm luôn
  const ServiceListScreen({super.key, this.category, this.timKiem = false});
  @override
  State<ServiceListScreen> createState() => _ServiceListScreenState();
}

class _ServiceListScreenState extends State<ServiceListScreen> {
  final _q = TextEditingController();
  int? _danhMucId;

  @override
  void initState() {
    super.initState();
    _danhMucId = widget.category?.id;
    WidgetsBinding.instance.addPostFrameCallback((_) {
      final sp = context.read<ServiceProvider>();
      if (sp.services.isEmpty) sp.loadServices();
      if (sp.categories.isEmpty) sp.loadCategories();
    });
  }

  @override
  void dispose() {
    _q.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final sp = context.watch<ServiceProvider>();
    final q = _q.text;
    final tenDanhMuc = {for (final c in sp.categories) c.id: c.ten};
    final list = sp.services.where((s) => (_danhMucId == null || s.danhMucId == _danhMucId) && DinhDang.khop(s.ten, q)).toList();

    return Scaffold(
      appBar: AppBar(title: Text(widget.category?.ten ?? 'Dịch vụ')),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 4, 16, 8),
            child: TextField(
              controller: _q,
              autofocus: widget.timKiem,
              textInputAction: TextInputAction.search,
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(
                hintText: 'Tìm dịch vụ',
                prefixIcon: const Icon(Icons.search_rounded),
                suffixIcon: _q.text.isEmpty
                    ? null
                    : IconButton(
                        tooltip: 'Xóa',
                        icon: const Icon(Icons.close_rounded),
                        onPressed: () => setState(_q.clear),
                      ),
              ),
            ),
          ),
          if (sp.categories.isNotEmpty)
            SizedBox(
              height: 48,
              child: ListView(
                scrollDirection: Axis.horizontal,
                padding: const EdgeInsets.symmetric(horizontal: 16),
                children: [
                  _chip('Tất cả', null),
                  for (final c in sp.categories) _chip(c.ten, c.id),
                ],
              ),
            ),
          Expanded(child: _body(sp, list, tenDanhMuc)),
        ],
      ),
    );
  }

  Widget _body(ServiceProvider sp, List<Service> list, Map<int, String> tenDanhMuc) {
    if (sp.services.isEmpty && sp.loading) return const SkeletonList(count: 5, height: 72);
    if (sp.services.isEmpty && sp.error != null) return ErrorState(onRetry: sp.loadServices);
    if (list.isEmpty) {
      return EmptyState(
        icon: Icons.search_off_rounded,
        title: 'Không có dịch vụ khớp',
        subtitle: _q.text.isEmpty ? null : 'Thử từ khóa ngắn hơn, vd "ổ cắm".',
      );
    }
    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 24),
      children: [
        NhomDong(
          children: [
            for (final s in list)
              ServiceRow(
                service: s,
                tenDanhMuc: tenDanhMuc[s.danhMucId],
                // Đang xem "Tất cả" thì ghi thêm danh mục để biết dịch vụ thuộc nghề nào
                phu: _danhMucId == null && tenDanhMuc[s.danhMucId] != null ? '${tenDanhMuc[s.danhMucId]} · tính theo ${s.donVi}' : null,
                onTap: () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => ServiceDetailScreen(serviceId: s.id))),
              ),
          ],
        ),
      ],
    );
  }

  Widget _chip(String label, int? id) {
    final on = _danhMucId == id;
    return Padding(
      padding: const EdgeInsets.only(right: 8),
      child: ChoiceChip(
        label: Text(label),
        selected: on,
        labelStyle: TextStyle(fontSize: 14, fontWeight: on ? FontWeight.w600 : FontWeight.w500, color: on ? Colors.white : AppTheme.text),
        side: BorderSide(color: on ? AppTheme.primary : AppTheme.border),
        onSelected: (_) => setState(() => _danhMucId = id),
      ),
    );
  }
}
