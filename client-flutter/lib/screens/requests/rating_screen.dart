import 'package:flutter/material.dart';
import '../../services/api_service.dart';
import '../../theme/app_theme.dart';
import '../../widgets/chung.dart';

class RatingScreen extends StatefulWidget {
  final int requestId;
  final int workerId;
  final String? tenTho;
  const RatingScreen({super.key, required this.requestId, required this.workerId, this.tenTho});
  @override
  State<RatingScreen> createState() => _RatingScreenState();
}

class _RatingScreenState extends State<RatingScreen> {
  int _stars = 5;
  final _comment = TextEditingController();
  bool _submitting = false;

  static const _nhan = ['Rất tệ', 'Chưa ổn', 'Bình thường', 'Tốt', 'Rất hài lòng'];

  @override
  void dispose() {
    _comment.dispose();
    super.dispose();
  }

  // Gửi POST /danh-gia thật
  Future<void> _submit() async {
    setState(() => _submitting = true);
    try {
      final nhanXet = _comment.text.trim();
      await ApiService.rate(yeuCauId: widget.requestId, soSao: _stars, noiDung: nhanXet.isEmpty ? null : nhanXet);
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Cảm ơn bạn đã đánh giá')));
      Navigator.of(context).pop(true);
    } catch (e) {
      // Hiện đúng câu server trả, vd "Bạn đã đánh giá yêu cầu này rồi"
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text('$e')));
    } finally {
      if (mounted) setState(() => _submitting = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final tt = Theme.of(context).textTheme;
    final ten = widget.tenTho ?? 'thợ';
    return Scaffold(
      appBar: AppBar(title: const Text('Đánh giá thợ')),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(16, 12, 16, 24),
        children: [
          Center(child: InitialsAvatar(name: ten, size: 72)),
          const SizedBox(height: 14),
          Text('$ten làm việc thế nào?', style: tt.headlineSmall, textAlign: TextAlign.center),
          const SizedBox(height: 18),
          Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: List.generate(5, (i) {
              final v = i + 1;
              return IconButton(
                tooltip: '$v sao',
                iconSize: 44,
                padding: const EdgeInsets.all(4),
                icon: Icon(v <= _stars ? Icons.star_rounded : Icons.star_outline_rounded, color: v <= _stars ? AppTheme.star : AppTheme.border),
                onPressed: () => setState(() => _stars = v),
              );
            }),
          ),
          Text(_nhan[_stars - 1], textAlign: TextAlign.center, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600, color: AppTheme.text)),
          const SizedBox(height: 24),
          TextField(
            controller: _comment,
            maxLines: 4,
            maxLength: 1000,
            textCapitalization: TextCapitalization.sentences,
            decoration: const InputDecoration(labelText: 'Nhận xét (không bắt buộc)', hintText: 'Đúng giờ, gọn gàng, giải thích rõ…', alignLabelWithHint: true),
          ),
        ],
      ),
      bottomNavigationBar: BottomActionBar(children: [
        NutChinh(label: 'Gửi đánh giá', busy: _submitting, onPressed: _submit),
      ]),
    );
  }
}
