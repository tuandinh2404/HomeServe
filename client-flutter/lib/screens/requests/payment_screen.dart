import 'package:flutter/material.dart';
import '../../services/api_service.dart';
import '../../theme/app_theme.dart';
import '../../utils/dinh_dang.dart';
import '../../widgets/chung.dart';

class PaymentScreen extends StatefulWidget {
  final int requestId;
  // Tổng báo giá của thợ (màn chi tiết truyền sang). Server tự tính lại khi thanh toán.
  final int tongTien;
  const PaymentScreen({super.key, required this.requestId, required this.tongTien});
  @override
  State<PaymentScreen> createState() => _PaymentScreenState();
}

class _PaymentScreenState extends State<PaymentScreen> {
  String _method = 'TIEN_MAT';
  bool _processing = false;

  static const _cachTra = {
    'TIEN_MAT': ('Tiền mặt', 'Trả trực tiếp cho thợ', Icons.payments_outlined),
    'CHUYEN_KHOAN': ('Chuyển khoản', 'Chuyển vào tài khoản thợ đưa', Icons.account_balance_outlined),
  };

  Future<void> _pay() async {
    setState(() => _processing = true);
    try {
      await ApiService.pay(yeuCauId: widget.requestId, hinhThuc: _method);
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Đã thanh toán. Đơn hoàn tất.')));
      Navigator.of(context).pop(true);
    } on ApiException catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    } catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Không gửi được. Kiểm tra mạng rồi thử lại.')));
    } finally {
      if (mounted) setState(() => _processing = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final tt = Theme.of(context).textTheme;
    return Scaffold(
      appBar: AppBar(title: const Text('Thanh toán')),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(16, 8, 16, 24),
        children: [
          // Khách chỉ cần biết số phải trả; hoa hồng là chuyện giữa thợ và sàn.
          Text('Số tiền cần trả', style: tt.bodyMedium),
          const SizedBox(height: 4),
          Text(DinhDang.tien(widget.tongTien), style: const TextStyle(fontSize: 34, fontWeight: FontWeight.w700, color: AppTheme.text, letterSpacing: -0.5, fontFeatures: AppTheme.soDeu)),
          const SizedBox(height: 4),
          Text('Đơn ${DinhDang.soPhieu(widget.requestId).toLowerCase()} · theo báo giá của thợ', style: tt.bodySmall?.copyWith(fontFeatures: AppTheme.soDeu)),
          const SectionHeader('Cách trả', padding: EdgeInsets.fromLTRB(0, 28, 0, 10)),
          RadioGroup<String>(
            groupValue: _method,
            onChanged: (v) => setState(() => _method = v ?? _method),
            child: NhomDong(children: [
              for (final e in _cachTra.entries)
                RadioListTile<String>(
                  value: e.key,
                  contentPadding: const EdgeInsets.symmetric(horizontal: 12, vertical: 2),
                  secondary: Icon(e.value.$3, color: _method == e.key ? AppTheme.primary : AppTheme.muted),
                  title: Text(e.value.$1, style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 15.5)),
                  subtitle: Text(e.value.$2, style: tt.bodySmall),
                  controlAffinity: ListTileControlAffinity.trailing,
                ),
            ]),
          ),
          const SizedBox(height: 16),
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Icon(Icons.info_outline_rounded, size: 18, color: AppTheme.muted),
              const SizedBox(width: 8),
              Expanded(child: Text('Chỉ xác nhận khi thợ đã sửa xong và bạn đã trả tiền. Sau đó bạn có thể đánh giá thợ.', style: tt.bodyMedium)),
            ],
          ),
        ],
      ),
      bottomNavigationBar: BottomActionBar(children: [
        NutChinh(label: 'Xác nhận đã trả ${DinhDang.tien(widget.tongTien)}', busy: _processing, onPressed: _pay),
      ]),
    );
  }
}
