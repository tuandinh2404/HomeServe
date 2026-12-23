import 'package:flutter/material.dart';
import '../theme/app_theme.dart';
import '../utils/dinh_dang.dart';

// Các mảnh giao diện dùng chung: trống, lỗi, khung chờ, thanh nút dưới đáy, avatar chữ cái, tiêu đề mục.

class EmptyState extends StatelessWidget {
  final String title;
  final String? subtitle;
  final IconData icon;
  final String? actionLabel;
  final VoidCallback? onAction;
  const EmptyState({super.key, required this.title, this.subtitle, this.icon = Icons.inbox_outlined, this.actionLabel, this.onAction});

  @override
  Widget build(BuildContext context) {
    return Center(
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 32, vertical: 40),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(icon, size: 40, color: AppTheme.muted),
            const SizedBox(height: 14),
            Text(title, style: Theme.of(context).textTheme.titleMedium, textAlign: TextAlign.center),
            if (subtitle != null) ...[
              const SizedBox(height: 6),
              Text(subtitle!, textAlign: TextAlign.center, style: Theme.of(context).textTheme.bodyMedium),
            ],
            if (actionLabel != null && onAction != null) ...[
              const SizedBox(height: 16),
              FilledButton.tonal(
                onPressed: onAction,
                style: FilledButton.styleFrom(minimumSize: const Size(0, 44), padding: const EdgeInsets.symmetric(horizontal: 20)),
                child: Text(actionLabel!),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

// Lỗi tải: nói rõ chuyện gì + nút thử lại (server Render ngủ thì lần đầu hay chậm)
class ErrorState extends StatelessWidget {
  final String? message;
  final VoidCallback onRetry;
  const ErrorState({super.key, this.message, required this.onRetry});
  @override
  Widget build(BuildContext context) => EmptyState(
        icon: Icons.cloud_off_rounded,
        title: 'Không tải được dữ liệu',
        subtitle: message ?? 'Kiểm tra mạng rồi thử lại.',
        actionLabel: 'Thử lại',
        onAction: onRetry,
      );
}

// Khung chờ: vài khối xám đúng hình thẻ thay vì vòng xoay giữa màn
class SkeletonList extends StatelessWidget {
  final int count;
  final double height;
  final EdgeInsets padding;
  const SkeletonList({super.key, this.count = 4, this.height = 116, this.padding = const EdgeInsets.fromLTRB(16, 8, 16, 16)});
  @override
  Widget build(BuildContext context) => ListView.separated(
        physics: const NeverScrollableScrollPhysics(),
        padding: padding,
        itemCount: count,
        separatorBuilder: (_, __) => const SizedBox(height: 12),
        itemBuilder: (_, __) => const _KhoiCho(),
      );
}

class _KhoiCho extends StatelessWidget {
  const _KhoiCho();
  @override
  Widget build(BuildContext context) {
    Widget vach(double w, double h) => Container(width: w, height: h, decoration: BoxDecoration(color: const Color(0xFFE8EBF1), borderRadius: BorderRadius.circular(6)));
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(color: AppTheme.surface, borderRadius: BorderRadius.circular(AppTheme.radius), border: Border.all(color: AppTheme.border)),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(children: [vach(150, 16), const Spacer(), vach(70, 22)]),
          const SizedBox(height: 10),
          vach(90, 12),
          const SizedBox(height: 18),
          vach(220, 12),
          const SizedBox(height: 8),
          vach(160, 12),
        ],
      ),
    );
  }
}

class LoadingView extends StatelessWidget {
  const LoadingView({super.key});
  @override
  Widget build(BuildContext context) => const Center(child: CircularProgressIndicator());
}

// Thanh nút cố định dưới đáy màn (hành động chính luôn trong tầm ngón cái)
class BottomActionBar extends StatelessWidget {
  final List<Widget> children;
  const BottomActionBar({super.key, required this.children});
  @override
  Widget build(BuildContext context) {
    return Container(
      decoration: const BoxDecoration(color: AppTheme.surface, border: Border(top: BorderSide(color: AppTheme.border))),
      child: SafeArea(
        top: false,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 12),
          child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.stretch, children: children),
        ),
      ),
    );
  }
}

// Nút chính có trạng thái đang gửi: khóa nút + vòng xoay nhỏ thay chữ
class NutChinh extends StatelessWidget {
  final String label;
  final VoidCallback? onPressed;
  final bool busy;
  final IconData? icon;
  const NutChinh({super.key, required this.label, this.onPressed, this.busy = false, this.icon});
  @override
  Widget build(BuildContext context) {
    final child = busy
        ? const SizedBox(height: 22, width: 22, child: CircularProgressIndicator(color: Colors.white, strokeWidth: 2.4))
        : Row(mainAxisSize: MainAxisSize.min, children: [
            if (icon != null) ...[Icon(icon, size: 20), const SizedBox(width: 8)],
            Flexible(child: Text(label, overflow: TextOverflow.ellipsis)),
          ]);
    return FilledButton(onPressed: busy ? null : onPressed, style: busy ? FilledButton.styleFrom(disabledBackgroundColor: AppTheme.primary) : null, child: child);
  }
}

// Avatar chữ cái cuối của tên (không có ảnh đại diện thì vẫn nhận ra người)
class InitialsAvatar extends StatelessWidget {
  final String name;
  final double size;
  final String? url;
  const InitialsAvatar({super.key, required this.name, this.size = 44, this.url});
  @override
  Widget build(BuildContext context) {
    final chu = Text(DinhDang.chuCai(name), style: TextStyle(color: AppTheme.primaryDark, fontWeight: FontWeight.w700, fontSize: size * 0.42));
    return Container(
      width: size,
      height: size,
      alignment: Alignment.center,
      clipBehavior: Clip.antiAlias,
      decoration: const BoxDecoration(color: AppTheme.primarySoft, shape: BoxShape.circle),
      child: (url != null && url!.isNotEmpty) ? Image.network(url!, width: size, height: size, fit: BoxFit.cover, errorBuilder: (_, __, ___) => chu) : chu,
    );
  }
}

// Tiêu đề mục: chữ đậm vừa + nút phụ bên phải (nếu có)
class SectionHeader extends StatelessWidget {
  final String title;
  final String? action;
  final VoidCallback? onAction;
  final EdgeInsets padding;
  const SectionHeader(this.title, {super.key, this.action, this.onAction, this.padding = const EdgeInsets.fromLTRB(16, 24, 8, 8)});
  @override
  Widget build(BuildContext context) => Padding(
        padding: padding,
        child: Row(
          children: [
            Expanded(child: Text(title, style: Theme.of(context).textTheme.titleMedium?.copyWith(fontSize: 17))),
            if (action != null) TextButton(onPressed: onAction, child: Text(action!)),
          ],
        ),
      );
}

// Khối trắng viền mảnh chứa các dòng, mỗi dòng cách nhau bằng đường kẻ (kiểu danh sách cài đặt Android)
class NhomDong extends StatelessWidget {
  final List<Widget> children;
  const NhomDong({super.key, required this.children});
  @override
  Widget build(BuildContext context) {
    final items = <Widget>[];
    for (var i = 0; i < children.length; i++) {
      if (i > 0) items.add(const Divider(height: 1, indent: 16, endIndent: 16));
      items.add(children[i]);
    }
    // Material (không phải Container) để hiệu ứng chạm của các dòng bên trong hiện được
    return Material(
      color: AppTheme.surface,
      clipBehavior: Clip.antiAlias,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(AppTheme.radius), side: const BorderSide(color: AppTheme.border)),
      child: Column(children: items),
    );
  }
}

// Một dòng thông tin: biểu tượng · nhãn nhỏ · giá trị
class DongThongTin extends StatelessWidget {
  final IconData icon;
  final String nhan;
  final String giaTri;
  const DongThongTin(this.icon, this.nhan, this.giaTri, {super.key});
  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Padding(padding: const EdgeInsets.only(top: 1), child: Icon(icon, size: 20, color: AppTheme.muted)),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(nhan, style: Theme.of(context).textTheme.bodySmall),
                  const SizedBox(height: 2),
                  Text(giaTri, style: const TextStyle(fontSize: 15, color: AppTheme.text, height: 1.4)),
                ],
              ),
            ),
          ],
        ),
      );
}
