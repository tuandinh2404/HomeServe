import 'dart:io';
import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';
import 'package:provider/provider.dart';
import '../../models/khu_vuc.dart';
import '../../providers/data_providers.dart';
import '../../services/api_service.dart';
import '../../theme/app_theme.dart';
import '../../utils/dinh_dang.dart';
import '../../widgets/chung.dart';
import 'request_detail_screen.dart';

class CreateRequestScreen extends StatefulWidget {
  final int? prefillServiceId;
  const CreateRequestScreen({super.key, this.prefillServiceId});
  @override
  State<CreateRequestScreen> createState() => _CreateRequestScreenState();
}

class _CreateRequestScreenState extends State<CreateRequestScreen> {
  final _form = GlobalKey<FormState>();
  final _desc = TextEditingController();
  final _addr = TextEditingController();
  final _time = TextEditingController();
  int? _serviceId;
  int? _khuVucId;
  DateTime? _thoiGianMongMuon;
  String? _anh; // đường dẫn ảnh trên máy; server lưu 1 ảnh (anh_url) nên chỉ cho chọn 1
  bool _submitting = false;

  List<KhuVuc> _khuVucs = [];
  bool _loadingKhuVuc = true;
  String? _khuVucError;

  // Lỗi theo từng trường trả về từ server (ví dụ: truong = "khu_vuc_id").
  final Map<String, String> _fieldErrors = {};

  @override
  void initState() {
    super.initState();
    _serviceId = widget.prefillServiceId;
    WidgetsBinding.instance.addPostFrameCallback((_) {
      final sp = context.read<ServiceProvider>();
      if (sp.services.isEmpty) sp.loadServices();
      _loadKhuVucs();
    });
  }

  @override
  void dispose() {
    _desc.dispose();
    _addr.dispose();
    _time.dispose();
    super.dispose();
  }

  Future<void> _loadKhuVucs() async {
    setState(() {
      _loadingKhuVuc = true;
      _khuVucError = null;
    });
    try {
      final list = await ApiService.khuVucs();
      if (!mounted) return;
      setState(() => _khuVucs = list);
    } catch (e) {
      if (!mounted) return;
      setState(() => _khuVucError = 'Không tải được khu vực');
    } finally {
      if (mounted) setState(() => _loadingKhuVuc = false);
    }
  }

  Future<void> _pickImage() async {
    final x = await ImagePicker().pickImage(source: ImageSource.gallery, imageQuality: 70, maxWidth: 1600);
    if (x != null) setState(() => _anh = x.path);
  }

  Future<void> _pickDateTime() async {
    final now = DateTime.now();
    final goiY = _thoiGianMongMuon ?? now.add(const Duration(hours: 2));
    final date = await showDatePicker(
      context: context,
      initialDate: goiY,
      firstDate: now,
      lastDate: now.add(const Duration(days: 60)),
      helpText: 'Chọn ngày thợ tới',
    );
    if (date == null || !mounted) return;
    final time = await showTimePicker(context: context, initialTime: TimeOfDay.fromDateTime(goiY), helpText: 'Chọn giờ thợ tới');
    if (time == null || !mounted) return;
    final picked = DateTime(date.year, date.month, date.day, time.hour, time.minute);
    setState(() {
      _thoiGianMongMuon = picked;
      _time.text = DinhDang.gio(picked);
      _fieldErrors.remove('thoi_gian_mong_muon');
    });
  }

  void _clearFieldError(String key) {
    if (_fieldErrors.containsKey(key)) setState(() => _fieldErrors.remove(key));
  }

  Future<void> _submit() async {
    setState(() => _fieldErrors.clear());
    if (!_form.currentState!.validate()) return;
    // Giờ hẹn đã qua (để form mở lâu) → server từ chối, báo trước cho rõ
    if (_thoiGianMongMuon!.isBefore(DateTime.now())) {
      setState(() => _fieldErrors['thoi_gian_mong_muon'] = 'Giờ hẹn đã qua, chọn lại');
      return;
    }

    setState(() => _submitting = true);
    try {
      String? anhUrl;
      if (_anh != null) anhUrl = await ApiService.uploadImage(_anh!);
      if (!mounted) return;
      final r = await context.read<RequestProvider>().create(
            dichVuId: _serviceId!,
            khuVucId: _khuVucId!,
            moTa: _desc.text.trim(),
            diaChi: _addr.text.trim(),
            thoiGianMongMuon: _thoiGianMongMuon!.toUtc().toIso8601String(),
            anhUrl: anhUrl,
          );
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Đã gửi yêu cầu. Quản trị sẽ chọn thợ cho bạn.')));
      Navigator.of(context).pushReplacement(MaterialPageRoute(builder: (_) => RequestDetailScreen(requestId: r.id)));
    } on ApiException catch (e) {
      if (!mounted) return;
      if (e.truong != null && e.truong!.isNotEmpty) {
        setState(() => _fieldErrors[e.truong!] = e.message);
      } else {
        ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
      }
    } catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Không gửi được. Kiểm tra mạng rồi thử lại.')));
    } finally {
      if (mounted) setState(() => _submitting = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final services = context.watch<ServiceProvider>().services;
    final chon = services.where((s) => s.id == _serviceId).firstOrNull;
    final tt = Theme.of(context).textTheme;
    return Scaffold(
      appBar: AppBar(title: const Text('Đặt thợ')),
      body: Form(
        key: _form,
        child: ListView(
          padding: const EdgeInsets.fromLTRB(16, 4, 16, 24),
          children: [
            _muc('Cần sửa gì'),
            DropdownButtonFormField<int>(
              initialValue: services.any((s) => s.id == _serviceId) ? _serviceId : null,
              isExpanded: true,
              menuMaxHeight: 420,
              style: Theme.of(context).textTheme.bodyLarge,
              decoration: InputDecoration(labelText: 'Dịch vụ', prefixIcon: const Icon(Icons.handyman_outlined), errorText: _fieldErrors['dich_vu_id']),
              items: services.map((s) => DropdownMenuItem(value: s.id, child: Text(s.ten, overflow: TextOverflow.ellipsis))).toList(),
              onChanged: (v) => setState(() {
                _serviceId = v;
                _clearFieldError('dich_vu_id');
              }),
              validator: (v) => v == null ? 'Chọn dịch vụ' : null,
            ),
            if (chon != null)
              Padding(
                padding: const EdgeInsets.fromLTRB(4, 8, 4, 0),
                child: Text(
                  'Giá tham khảo ${DinhDang.tien(chon.giaSan)} – ${DinhDang.tien(chon.giaTran)} / ${chon.donVi}',
                  style: tt.bodyMedium?.copyWith(fontFeatures: AppTheme.soDeu),
                ),
              ),
            const SizedBox(height: 14),
            TextFormField(
              controller: _desc,
              maxLines: 3,
              maxLength: 500,
              textCapitalization: TextCapitalization.sentences,
              decoration: InputDecoration(
                labelText: 'Mô tả chỗ hỏng',
                hintText: 'Vd: ổ cắm phòng khách bị cháy đen, không có điện',
                alignLabelWithHint: true,
                errorText: _fieldErrors['mo_ta'],
              ),
              onChanged: (_) => _clearFieldError('mo_ta'),
              validator: (v) => (v == null || v.trim().length < 5) ? 'Mô tả ít nhất 5 ký tự để thợ hiểu việc' : null,
            ),
            _muc('Thợ tới đâu, lúc nào'),
            TextFormField(
              controller: _addr,
              textCapitalization: TextCapitalization.words,
              decoration: InputDecoration(
                  labelText: 'Địa chỉ', hintText: 'Số nhà, tên đường', prefixIcon: const Icon(Icons.place_outlined), errorText: _fieldErrors['dia_chi']),
              onChanged: (_) => _clearFieldError('dia_chi'),
              validator: (v) => (v == null || v.trim().length < 5) ? 'Nhập địa chỉ đầy đủ (số nhà, tên đường)' : null,
            ),
            const SizedBox(height: 14),
            DropdownButtonFormField<int>(
              initialValue: _khuVucId,
              isExpanded: true,
              menuMaxHeight: 420,
              style: Theme.of(context).textTheme.bodyLarge,
              decoration: InputDecoration(
                labelText: _loadingKhuVuc ? 'Đang tải khu vực' : 'Khu vực',
                prefixIcon: const Icon(Icons.map_outlined),
                errorText: _fieldErrors['khu_vuc_id'] ?? _khuVucError,
                suffixIcon: _khuVucError != null ? IconButton(tooltip: 'Tải lại', icon: const Icon(Icons.refresh_rounded), onPressed: _loadKhuVucs) : null,
              ),
              items: _khuVucs.map((k) => DropdownMenuItem(value: k.id, child: Text(k.ten))).toList(),
              onChanged: _loadingKhuVuc
                  ? null
                  : (v) => setState(() {
                        _khuVucId = v;
                        _clearFieldError('khu_vuc_id');
                      }),
              validator: (v) => v == null ? 'Chọn khu vực để tìm thợ gần bạn' : null,
            ),
            const SizedBox(height: 14),
            TextFormField(
              controller: _time,
              readOnly: true,
              onTap: _pickDateTime,
              decoration: InputDecoration(
                labelText: 'Giờ hẹn',
                prefixIcon: const Icon(Icons.event_outlined),
                suffixIcon: const Icon(Icons.expand_more_rounded),
                errorText: _fieldErrors['thoi_gian_mong_muon'],
              ),
              validator: (_) => _thoiGianMongMuon == null ? 'Chọn giờ thợ tới' : null,
            ),
            _muc('Ảnh chỗ hỏng', phu: 'Không bắt buộc, giúp thợ chuẩn bị đúng đồ'),
            _oAnh(),
            if (_fieldErrors['anh_url'] != null)
              Padding(
                padding: const EdgeInsets.only(top: 6),
                child: Text(_fieldErrors['anh_url']!, style: const TextStyle(color: AppTheme.danger, fontSize: 12.5)),
              ),
          ],
        ),
      ),
      bottomNavigationBar: BottomActionBar(children: [
        NutChinh(label: 'Gửi yêu cầu', busy: _submitting, onPressed: _submit),
      ]),
    );
  }

  Widget _oAnh() {
    final r = BorderRadius.circular(AppTheme.radius);
    if (_anh == null) {
      return Material(
        color: AppTheme.surface,
        shape: RoundedRectangleBorder(borderRadius: r, side: const BorderSide(color: AppTheme.border)),
        child: InkWell(
          borderRadius: r,
          onTap: _pickImage,
          child: const SizedBox(
            height: 88,
            child: Row(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                Icon(Icons.add_photo_alternate_outlined, color: AppTheme.primary),
                SizedBox(width: 10),
                Text('Chọn ảnh từ máy', style: TextStyle(color: AppTheme.primary, fontWeight: FontWeight.w600, fontSize: 15)),
              ],
            ),
          ),
        ),
      );
    }
    return Row(
      children: [
        ClipRRect(borderRadius: r, child: Image.file(File(_anh!), width: 96, height: 96, fit: BoxFit.cover)),
        const SizedBox(width: 14),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              TextButton.icon(onPressed: _pickImage, icon: const Icon(Icons.swap_horiz_rounded, size: 19), label: const Text('Đổi ảnh')),
              TextButton.icon(
                onPressed: () => setState(() => _anh = null),
                icon: const Icon(Icons.delete_outline_rounded, size: 19),
                label: const Text('Bỏ ảnh'),
                style: TextButton.styleFrom(foregroundColor: AppTheme.danger),
              ),
            ],
          ),
        ),
      ],
    );
  }

  Widget _muc(String t, {String? phu}) => Padding(
        padding: const EdgeInsets.fromLTRB(2, 22, 2, 10),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(t, style: Theme.of(context).textTheme.titleMedium?.copyWith(fontSize: 17)),
            if (phu != null) ...[const SizedBox(height: 2), Text(phu, style: Theme.of(context).textTheme.bodySmall)],
          ],
        ),
      );
}
