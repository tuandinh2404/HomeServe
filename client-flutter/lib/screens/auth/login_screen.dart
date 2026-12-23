import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../providers/auth_provider.dart';
import '../../theme/app_theme.dart';
import '../../widgets/chung.dart';
import 'register_screen.dart';
import '../home/home_screen.dart';

// Logo chữ: ô vuông màu mực + chữ HomeServe (dùng ở đăng nhập, đăng ký, màn chờ)
class LogoHomeServe extends StatelessWidget {
  final bool trang; // true = chữ trắng (trên nền màu mực)
  const LogoHomeServe({super.key, this.trang = false});
  @override
  Widget build(BuildContext context) => Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Container(
            width: 40,
            height: 40,
            decoration: BoxDecoration(color: trang ? Colors.white : AppTheme.primary, borderRadius: BorderRadius.circular(11)),
            child: Icon(Icons.home_repair_service_rounded, color: trang ? AppTheme.primary : Colors.white, size: 22),
          ),
          const SizedBox(width: 10),
          Text('HomeServe', style: TextStyle(fontSize: 21, fontWeight: FontWeight.w700, letterSpacing: -0.3, color: trang ? Colors.white : AppTheme.text)),
        ],
      );
}

class LoginScreen extends StatefulWidget {
  const LoginScreen({super.key});
  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _form = GlobalKey<FormState>();
  final _email = TextEditingController();
  final _pass = TextEditingController();
  bool _obscure = true;

  @override
  void dispose() {
    _email.dispose();
    _pass.dispose();
    super.dispose();
  }

  Future<void> _login() async {
    FocusScope.of(context).unfocus();
    if (!_form.currentState!.validate()) return;
    final ok = await context.read<AuthProvider>().login(_email.text.trim(), _pass.text);
    if (ok && mounted) {
      Navigator.of(context).pushReplacement(MaterialPageRoute(builder: (_) => const HomeScreen()));
    }
  }

  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthProvider>();
    final tt = Theme.of(context).textTheme;
    return GestureDetector(
      onTap: () => FocusScope.of(context).unfocus(), // chạm chỗ trống để ẩn bàn phím
      child: Scaffold(
        body: SafeArea(
          child: Form(
            key: _form,
            child: ListView(
              padding: const EdgeInsets.fromLTRB(24, 28, 24, 24),
              children: [
                const Align(alignment: Alignment.centerLeft, child: LogoHomeServe()),
                const SizedBox(height: 48),
                Text('Đăng nhập', style: tt.headlineMedium),
                const SizedBox(height: 6),
                Text('Đặt thợ sửa điện, nước, máy lạnh tận nhà.', style: tt.bodyLarge?.copyWith(color: AppTheme.text2)),
                const SizedBox(height: 28),
                TextFormField(
                  controller: _email,
                  keyboardType: TextInputType.emailAddress,
                  autofillHints: const [AutofillHints.email],
                  textInputAction: TextInputAction.next,
                  decoration: const InputDecoration(labelText: 'Email', prefixIcon: Icon(Icons.mail_outline_rounded)),
                  validator: (v) => (v == null || !v.contains('@')) ? 'Nhập email đúng dạng, vd ten@gmail.com' : null,
                ),
                const SizedBox(height: 14),
                TextFormField(
                  controller: _pass,
                  obscureText: _obscure,
                  autofillHints: const [AutofillHints.password],
                  textInputAction: TextInputAction.done,
                  onFieldSubmitted: (_) => _login(),
                  decoration: InputDecoration(
                    labelText: 'Mật khẩu',
                    prefixIcon: const Icon(Icons.lock_outline_rounded),
                    suffixIcon: IconButton(
                      tooltip: _obscure ? 'Hiện mật khẩu' : 'Ẩn mật khẩu',
                      icon: Icon(_obscure ? Icons.visibility_outlined : Icons.visibility_off_outlined),
                      onPressed: () => setState(() => _obscure = !_obscure),
                    ),
                  ),
                  validator: (v) => (v == null || v.length < 6) ? 'Mật khẩu ít nhất 6 ký tự' : null,
                ),
                if (auth.error != null) ...[
                  const SizedBox(height: 14),
                  LoiForm(auth.error!),
                ],
                const SizedBox(height: 24),
                NutChinh(label: 'Đăng nhập', busy: auth.loading, onPressed: _login),
                const SizedBox(height: 8),
                Row(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    Text('Chưa có tài khoản?', style: tt.bodyMedium),
                    TextButton(
                      onPressed: () async {
                        await Navigator.of(context).push(MaterialPageRoute(builder: (_) => const RegisterScreen()));
                        if (context.mounted) context.read<AuthProvider>().xoaLoi(); // không mang lỗi đăng ký về đây
                      },
                      child: const Text('Đăng ký'),
                    ),
                  ],
                ),
                const SizedBox(height: 28),
                // Dành cho buổi demo / giảng viên chấm: điền sẵn tài khoản khách mẫu có sẵn đơn
                Center(
                  child: TextButton.icon(
                    onPressed: () => setState(() {
                      _email.text = 'khach@homeserve.vn';
                      _pass.text = '123456';
                    }),
                    icon: const Icon(Icons.person_search_outlined, size: 19),
                    label: const Text('Dùng tài khoản mẫu'),
                    style: TextButton.styleFrom(foregroundColor: AppTheme.text2),
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

// Hộp lỗi dưới form: nền đỏ nhạt + biểu tượng, đọc được ngay (màn đăng ký dùng lại)
class LoiForm extends StatelessWidget {
  final String text;
  const LoiForm(this.text, {super.key});
  @override
  Widget build(BuildContext context) => Container(
        padding: const EdgeInsets.all(12),
        decoration: BoxDecoration(color: AppTheme.dangerSoft, borderRadius: BorderRadius.circular(AppTheme.radiusSm)),
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Icon(Icons.error_outline_rounded, color: AppTheme.danger, size: 20),
            const SizedBox(width: 10),
            Expanded(child: Text(text, style: const TextStyle(color: AppTheme.danger, fontSize: 14, height: 1.4))),
          ],
        ),
      );
}
