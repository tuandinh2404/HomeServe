import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../providers/auth_provider.dart';
import '../../providers/data_providers.dart';
import '../../theme/app_theme.dart';
import '../../widgets/chung.dart';
import '../auth/login_screen.dart';

// Tài khoản: thông tin thật từ /auth/toi + đăng xuất (có hỏi lại).
// Đã bỏ công tắc "dữ liệu mẫu" giả và khu vực ghi cứng "Hà Nội" của bản cũ.
class ProfileScreen extends StatelessWidget {
  final bool embedded;
  const ProfileScreen({super.key, this.embedded = false});

  Future<void> _dangXuat(BuildContext context) async {
    final ok = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Đăng xuất?'),
        content: const Text('Bạn cần đăng nhập lại để xem và đặt đơn.'),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Ở lại')),
          TextButton(onPressed: () => Navigator.pop(ctx, true), style: TextButton.styleFrom(foregroundColor: AppTheme.danger), child: const Text('Đăng xuất')),
        ],
      ),
    );
    if (ok != true || !context.mounted) return;
    context.read<RequestProvider>().xoa();
    await context.read<AuthProvider>().logout();
    if (context.mounted) {
      Navigator.of(context).pushAndRemoveUntil(MaterialPageRoute(builder: (_) => const LoginScreen()), (_) => false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final user = context.watch<AuthProvider>().user;
    final tt = Theme.of(context).textTheme;
    return Scaffold(
      appBar: AppBar(title: const Text('Tài khoản'), automaticallyImplyLeading: !embedded),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(16, 8, 16, 24),
        children: [
          Row(
            children: [
              InitialsAvatar(name: user?.hoTen ?? '?', url: user?.anhDaiDien, size: 64),
              const SizedBox(width: 16),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(user?.hoTen ?? 'Khách', style: tt.headlineSmall),
                    const SizedBox(height: 2),
                    Text(user?.email ?? '', style: tt.bodyMedium),
                  ],
                ),
              ),
            ],
          ),
          const SizedBox(height: 24),
          NhomDong(children: [
            DongThongTin(Icons.phone_outlined, 'Số điện thoại', (user?.sdt ?? '').isEmpty ? 'Chưa có' : user!.sdt!),
            DongThongTin(Icons.mail_outline_rounded, 'Email', user?.email ?? ''),
            const DongThongTin(Icons.badge_outlined, 'Loại tài khoản', 'Khách hàng'),
          ]),
          const SizedBox(height: 16),
          NhomDong(children: [
            ListTile(
              leading: const Icon(Icons.logout_rounded, color: AppTheme.danger),
              title: const Text('Đăng xuất', style: TextStyle(color: AppTheme.danger, fontWeight: FontWeight.w600, fontSize: 15.5)),
              onTap: () => _dangXuat(context),
            ),
          ]),
          const SizedBox(height: 28),
          Text('HomeServe · nhóm CTRL C CTRL V', textAlign: TextAlign.center, style: tt.bodySmall),
        ],
      ),
    );
  }
}
