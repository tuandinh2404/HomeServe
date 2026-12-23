import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:provider/provider.dart';
import '../providers/auth_provider.dart';
import '../theme/app_theme.dart';
import 'auth/login_screen.dart';
import 'home/home_screen.dart';

// Màn chờ lúc mở app: nền màu mực + logo hiện dần, trong lúc kiểm tra token đã lưu
class SplashScreen extends StatefulWidget {
  const SplashScreen({super.key});
  @override
  State<SplashScreen> createState() => _SplashScreenState();
}

class _SplashScreenState extends State<SplashScreen> with SingleTickerProviderStateMixin {
  late final AnimationController _c = AnimationController(vsync: this, duration: const Duration(milliseconds: 500))..forward();
  late final Animation<double> _hien = CurvedAnimation(parent: _c, curve: Curves.easeOutCubic);

  @override
  void initState() {
    super.initState();
    _bootstrap();
  }

  Future<void> _bootstrap() async {
    final auth = context.read<AuthProvider>();
    // Chờ đủ cả 2: kiểm tra token và tối thiểu 700ms để logo không nháy rồi mất
    await Future.wait([auth.init(), Future.delayed(const Duration(milliseconds: 700))]);
    if (!mounted) return;
    Navigator.of(context).pushReplacement(
      PageRouteBuilder(
        pageBuilder: (_, __, ___) => auth.isLoggedIn ? const HomeScreen() : const LoginScreen(),
        transitionsBuilder: (_, a, __, child) => FadeTransition(opacity: a, child: child),
        transitionDuration: const Duration(milliseconds: 250),
      ),
    );
  }

  @override
  void dispose() {
    _c.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return AnnotatedRegion<SystemUiOverlayStyle>(
      value: SystemUiOverlayStyle.light,
      child: Scaffold(
        backgroundColor: AppTheme.primary,
        body: Center(
          child: FadeTransition(
            opacity: _hien,
            child: SlideTransition(
              position: Tween(begin: const Offset(0, 0.15), end: Offset.zero).animate(_hien),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  const LogoHomeServe(trang: true),
                  const SizedBox(height: 10),
                  Text('Thợ sửa chữa tận nhà', style: TextStyle(color: Colors.white.withValues(alpha: 0.75), fontSize: 15)),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}
