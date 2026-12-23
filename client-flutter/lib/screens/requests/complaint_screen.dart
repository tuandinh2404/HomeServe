import 'package:flutter/material.dart';
import '../../services/api_service.dart';
import '../../theme/app_theme.dart';
import '../../utils/dinh_dang.dart';
import '../../widgets/chung.dart';

class ComplaintScreen extends StatefulWidget {
  final int requestId;
  const ComplaintScreen({super.key, required this.requestId});
  @override
  State<ComplaintScreen> createState() => _ComplaintScreenState();
}

class _ComplaintScreenState extends State<ComplaintScreen> {
  // Đúng 4 giá trị server chấp nhận ở cột khieu_nai.loai
  static const _loai = {
    'GIA_VUOT_TRAN': 'Giá cao hơn giá trần',
    'CHAT_LUONG': 'Sửa chưa tốt',
    'THAI_DO': 'Thái độ thợ',
    'KHAC': 'Chuyện khác',
  };
  String _chon = 'CHAT_LUONG';
  final _content = TextEditingController();
  String? _loi;
  bool _submitting = false;

  @override
  void dispose() {
    _content.dispose();
    super.dispose();
  }

  // Gửi POST /khieu-nai thật
  Future<void> _submit() async {
    if (_content.text.trim().length < 5) {
      setState(() => _loi = 'Kể rõ hơn một chút (ít nhất 5 ký tự)');
      return;
    }
    setState(() => _submitting = true);
    try {
      await ApiService.complain(yeuCauId: widget.requestId, loai: _chon, noiDung: _content.text.trim());
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Đã gửi khiếu nại')));
      Navigator.of(context).pop(true);
    } catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text('$e')));
    } finally {
      if (mounted) setState(() => _submitting = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final tt = Theme.of(context).textTheme;
    return Scaffold(
      appBar: AppBar(title: const Text('Gửi khiếu nại')),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(16, 4, 16, 24),
        children: [
          Text('Đơn ${DinhDang.soPhieu(widget.requestId).toLowerCase()}', style: tt.bodyMedium?.copyWith(fontFeatures: AppTheme.soDeu)),
          const SectionHeader('Vấn đề là gì', padding: EdgeInsets.fromLTRB(0, 16, 0, 10)),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: [
              for (final e in _loai.entries)
                ChoiceChip(
                  label: Text(e.value),
                  selected: _chon == e.key,
                  labelStyle: TextStyle(fontSize: 14, fontWeight: _chon == e.key ? FontWeight.w600 : FontWeight.w500, color: _chon == e.key ? Colors.white : AppTheme.text),
                  side: BorderSide(color: _chon == e.key ? AppTheme.primary : AppTheme.border),
                  onSelected: (_) => setState(() => _chon = e.key),
                ),
            ],
          ),
          const SectionHeader('Chuyện gì đã xảy ra', padding: EdgeInsets.fromLTRB(0, 22, 0, 10)),
          TextField(
            controller: _content,
            maxLines: 6,
            maxLength: 2000,
            textCapitalization: TextCapitalization.sentences,
            onChanged: (_) {
              if (_loi != null) setState(() => _loi = null);
            },
            decoration: InputDecoration(hintText: 'Kể ngắn gọn: thợ làm gì, sai ở đâu, bạn muốn xử lý thế nào', alignLabelWithHint: true, errorText: _loi),
          ),
          const SizedBox(height: 8),
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Icon(Icons.shield_outlined, size: 18, color: AppTheme.muted),
              const SizedBox(width: 8),
              Expanded(child: Text('Quản trị xem xét và ghi quyết định cho khiếu nại này.', style: tt.bodyMedium)),
            ],
          ),
        ],
      ),
      bottomNavigationBar: BottomActionBar(children: [
        NutChinh(label: 'Gửi khiếu nại', busy: _submitting, onPressed: _submit),
      ]),
    );
  }
}
