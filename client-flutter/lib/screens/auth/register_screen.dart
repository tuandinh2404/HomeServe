import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../providers/auth_provider.dart';
import '../../widgets/chung.dart';
import 'login_screen.dart';
import '../home/home_screen.dart';

class RegisterScreen extends StatefulWidget {
  const RegisterScreen({super.key});
  @override
  State<RegisterScreen> createState() => _RegisterScreenState();
}

class _RegisterScreenState extends State<RegisterScreen> {
  final _form = GlobalKey<FormState>();
  final _name = TextEditingController();
  final _email = TextEditingController();
  final _phone = TextEditingController();
  final _pass = TextEditingController();
  bool _obscure = true;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) => context.read<AuthProvider>().xoaLoi());
  }

  @override
  void dispose() {
    for (final c in [_name, _email, _phone, _pass]) {
      c.dispose();
    }
    super.dispose();
  }

  Future<void> _dangKy() async {
    FocusScope.of(context).unfocus();
    if (!_form.currentState!.validate()) return;
    final ok = await context.read<AuthProvider>().register(_email.text.trim(), _pass.text, _name.text.trim(), _phone.text.trim());
    if (ok && mounted) {
      Navigator.of(context).pushAndRemoveUntil(MaterialPageRoute(builder: (_) => const HomeScreen()), (_) => false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthProvider>();
    final tt = Theme.of(context).textTheme;
    return GestureDetector(
      onTap: () => FocusScope.of(context).unfocus(),
      child: Scaffold(
        appBar: AppBar(),
        body: Form(
          key: _form,
          child: ListView(
            padding: const EdgeInsets.fromLTRB(24, 0, 24, 24),
            children: [
              Text('Tạo tài khoản', style: tt.headlineMedium),
              const SizedBox(height: 6),
              Text('Một phút để bắt đầu đặt thợ.', style: tt.bodyLarge?.copyWith(color: tt.bodyMedium?.color)),
              const SizedBox(height: 28),
              _field(_name, 'Họ và tên', Icons.person_outline_rounded, (v) => (v == null || v.trim().length < 2) ? 'Nhập họ tên' : null,
                  cap: TextCapitalization.words, hints: const [AutofillHints.name]),
              const SizedBox(height: 14),
              _field(_email, 'Email', Icons.mail_outline_rounded, (v) => (v == null || !v.contains('@')) ? 'Nhập email đúng dạng, vd ten@gmail.com' : null,
                  type: TextInputType.emailAddress, hints: const [AutofillHints.email]),
              const SizedBox(height: 14),
              // Cùng luật với server: số 0 đầu, 10–11 chữ số
              _field(_phone, 'Số điện thoại', Icons.phone_outlined, (v) => RegExp(r'^0\d{9,10}$').hasMatch((v ?? '').trim()) ? null : 'Số điện thoại 10–11 số, bắt đầu bằng 0',
                  type: TextInputType.phone, hints: const [AutofillHints.telephoneNumber]),
              const SizedBox(height: 14),
              TextFormField(
                controller: _pass,
                obscureText: _obscure,
                textInputAction: TextInputAction.done,
                onFieldSubmitted: (_) => _dangKy(),
                decoration: InputDecoration(
                  labelText: 'Mật khẩu',
                  helperText: 'Ít nhất 6 ký tự',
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
              NutChinh(label: 'Tạo tài khoản', busy: auth.loading, onPressed: _dangKy),
            ],
          ),
        ),
      ),
    );
  }

  Widget _field(TextEditingController c, String label, IconData icon, String? Function(String?) v,
      {TextInputType? type, TextCapitalization cap = TextCapitalization.none, List<String>? hints}) {
    return TextFormField(
      controller: c,
      keyboardType: type,
      textCapitalization: cap,
      autofillHints: hints,
      textInputAction: TextInputAction.next,
      decoration: InputDecoration(labelText: label, prefixIcon: Icon(icon)),
      validator: v,
    );
  }
}
