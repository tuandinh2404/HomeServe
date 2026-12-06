import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';
import '../../models/khu_vuc.dart';
import '../../providers/data_providers.dart';
import '../../services/api_service.dart';
import '../../theme/app_theme.dart';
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
  final List<String> _images = [];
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
      context.read<ServiceProvider>().loadServices();
      _loadKhuVucs();
    });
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
      setState(() => _khuVucError = e.toString());
    } finally {
      if (mounted) setState(() => _loadingKhuVuc = false);
    }
  }

  Future<void> _pickImage() async {
    final picker = ImagePicker();
    final x = await picker.pickImage(source: ImageSource.gallery, imageQuality: 70);
    if (x != null) setState(() => _images.add(x.path));
  }

  Future<void> _pickDateTime() async {
    final now = DateTime.now();
    final date = await showDatePicker(
      context: context,
      initialDate: _thoiGianMongMuon ?? now.add(const Duration(hours: 1)),
      firstDate: now,
      lastDate: now.add(const Duration(days: 365)),
    );
    if (date == null || !mounted) return;
    final time = await showTimePicker(
      context: context,
      initialTime: TimeOfDay.fromDateTime(_thoiGianMongMuon ?? now.add(const Duration(hours: 1))),
    );
    if (time == null || !mounted) return;
    final picked = DateTime(date.year, date.month, date.day, time.hour, time.minute);
    setState(() {
      _thoiGianMongMuon = picked;
      _time.text = DateFormat('dd/MM/yyyy HH:mm').format(picked);
      _fieldErrors.remove('thoi_gian_mong_muon');
    });
  }

  void _clearFieldError(String key) {
    if (_fieldErrors.containsKey(key)) {
      setState(() => _fieldErrors.remove(key));
    }
  }

  Future<void> _submit() async {
    setState(() => _fieldErrors.clear());
    if (!_form.currentState!.validate()) return;
    if (_serviceId == null) {
      ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Chọn dịch vụ')));
      return;
    }
    if (_khuVucId == null) {
      setState(() => _fieldErrors['khu_vuc_id'] = 'Chọn khu vực');
      return;
    }
    if (_thoiGianMongMuon == null) {
      setState(() => _fieldErrors['thoi_gian_mong_muon'] = 'Chọn thời gian mong muốn');
      return;
    }

    setState(() => _submitting = true);
    try {
      String? anhUrl;
      if (_images.isNotEmpty) {
        anhUrl = await ApiService.uploadImage(_images.first);
      }

      final thoiGianIso = _thoiGianMongMuon!.toUtc().toIso8601String();
      if (!mounted) return;
      final r = await context.read<RequestProvider>().create(
            dichVuId: _serviceId!,
            khuVucId: _khuVucId!,
            moTa: _desc.text.trim(),
            diaChi: _addr.text.trim(),
            thoiGianMongMuon: thoiGianIso,
            anhUrl: anhUrl,
          );
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Đã tạo yêu cầu thành công')));
      Navigator.of(context).pushReplacement(MaterialPageRoute(builder: (_) => RequestDetailScreen(requestId: r.id)));
    } on ApiException catch (e) {
      if (!mounted) return;
      if (e.truong != null && e.truong!.isNotEmpty) {
        setState(() => _fieldErrors[e.truong!] = e.message);
      } else {
        ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text('Lỗi: $e')));
      }
    } finally {
      if (mounted) setState(() => _submitting = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final sp = context.watch<ServiceProvider>();
    final services = sp.services;
    return Scaffold(
      backgroundColor: AppTheme.bg,
      appBar: AppBar(backgroundColor: AppTheme.bg, foregroundColor: AppTheme.text, elevation: 0, title: const Text('Tạo yêu cầu')),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(20),
        child: Form(
          key: _form,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              _sectionTitle('Thông tin dịch vụ'),
              const SizedBox(height: 10),
              DropdownButtonFormField<int>(
                initialValue: _serviceId,
                decoration: InputDecoration(
                  labelText: 'Dịch vụ',
                  prefixIcon: const Icon(Icons.build_outlined),
                  errorText: _fieldErrors['dich_vu_id'],
                ),
                items: services.map((s) => DropdownMenuItem(value: s.id, child: Text(s.ten))).toList(),
                onChanged: (v) => setState(() {
                  _serviceId = v;
                  _clearFieldError('dich_vu_id');
                }),
                validator: (v) => v == null ? 'Chọn dịch vụ' : null,
              ),
              const SizedBox(height: 14),
              TextFormField(
                controller: _desc,
                maxLines: 3,
                decoration: InputDecoration(
                  labelText: 'Mô tả vấn đề',
                  prefixIcon: const Icon(Icons.description_outlined),
                  alignLabelWithHint: true,
                  errorText: _fieldErrors['mo_ta'],
                ),
                onChanged: (_) => _clearFieldError('mo_ta'),
                validator: (v) => (v == null || v.trim().length < 5) ? 'Mô tả ít nhất 5 ký tự' : null,
              ),
              const SizedBox(height: 20),
              _sectionTitle('Địa điểm'),
              const SizedBox(height: 10),
              TextFormField(
                controller: _addr,
                decoration: InputDecoration(
                  labelText: 'Địa chỉ',
                  prefixIcon: const Icon(Icons.location_on_outlined),
                  errorText: _fieldErrors['dia_chi'],
                ),
                onChanged: (_) => _clearFieldError('dia_chi'),
                validator: (v) => (v == null || v.trim().isEmpty) ? 'Nhập địa chỉ' : null,
              ),
              const SizedBox(height: 14),
              DropdownButtonFormField<int>(
                initialValue: _khuVucId,
                decoration: InputDecoration(
                  labelText: 'Khu vực',
                  prefixIcon: const Icon(Icons.map_outlined),
                  errorText: _fieldErrors['khu_vuc_id'] ?? _khuVucError,
                  helperText: _loadingKhuVuc ? 'Đang tải danh sách khu vực...' : null,
                ),
                items: _khuVucs.map((k) => DropdownMenuItem(value: k.id, child: Text(k.ten))).toList(),
                onChanged: _loadingKhuVuc
                    ? null
                    : (v) => setState(() {
                          _khuVucId = v;
                          _clearFieldError('khu_vuc_id');
                        }),
                validator: (v) => v == null ? 'Chọn khu vực' : null,
              ),
              if (_khuVucError != null)
                Padding(
                  padding: const EdgeInsets.only(top: 6),
                  child: TextButton.icon(
                    onPressed: _loadKhuVucs,
                    icon: const Icon(Icons.refresh, size: 18),
                    label: const Text('Tải lại khu vực'),
                  ),
                ),
              const SizedBox(height: 14),
              TextFormField(
                controller: _time,
                readOnly: true,
                onTap: _pickDateTime,
                decoration: InputDecoration(
                  labelText: 'Thời gian mong muốn',
                  prefixIcon: const Icon(Icons.schedule_rounded),
                  suffixIcon: const Icon(Icons.calendar_today_outlined, size: 18),
                  errorText: _fieldErrors['thoi_gian_mong_muon'],
                ),
                validator: (_) => _thoiGianMongMuon == null ? 'Chọn thời gian mong muốn' : null,
              ),
              const SizedBox(height: 20),
              _sectionTitle('Hình ảnh'),
              const SizedBox(height: 10),
              GestureDetector(
                onTap: _pickImage,
                child: Container(
                  height: 96,
                  decoration: BoxDecoration(
                    color: AppTheme.surface,
                    borderRadius: BorderRadius.circular(12),
                    border: Border.all(color: AppTheme.border, style: BorderStyle.solid),
                  ),
                  child: _images.isEmpty
                      ? const Center(
                          child: Column(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Icon(Icons.add_photo_alternate_outlined, color: AppTheme.muted),
                              SizedBox(height: 4),
                              Text('Thêm ảnh', style: TextStyle(color: AppTheme.muted, fontSize: 13)),
                            ],
                          ),
                        )
                      : ListView.separated(
                          scrollDirection: Axis.horizontal,
                          padding: const EdgeInsets.all(8),
                          itemCount: _images.length + 1,
                          separatorBuilder: (_, __) => const SizedBox(width: 8),
                          itemBuilder: (_, i) {
                            if (i == _images.length) {
                              return Container(
                                width: 80,
                                decoration: BoxDecoration(color: AppTheme.bg, borderRadius: BorderRadius.circular(8)),
                                child: const Icon(Icons.add, color: AppTheme.muted),
                              );
                            }
                            return Stack(
                              children: [
                                ClipRRect(
                                  borderRadius: BorderRadius.circular(8),
                                  child: Container(
                                    width: 80,
                                    color: AppTheme.bg,
                                    child: const Icon(Icons.image, color: AppTheme.muted),
                                  ),
                                ),
                                Positioned(
                                  top: 2,
                                  right: 2,
                                  child: GestureDetector(
                                    onTap: () => setState(() => _images.removeAt(i)),
                                    child: Container(
                                      padding: const EdgeInsets.all(2),
                                      decoration: const BoxDecoration(color: Colors.black54, shape: BoxShape.circle),
                                      child: const Icon(Icons.close, size: 14, color: Colors.white),
                                    ),
                                  ),
                                ),
                              ],
                            );
                          },
                        ),
                ),
              ),
              if (_fieldErrors['anh_url'] != null)
                Padding(
                  padding: const EdgeInsets.only(top: 6),
                  child: Text(_fieldErrors['anh_url']!, style: const TextStyle(color: AppTheme.danger, fontSize: 12)),
                ),
              const SizedBox(height: 24),
              ElevatedButton(
                onPressed: _submitting ? null : _submit,
                child: _submitting
                    ? const SizedBox(height: 22, width: 22, child: CircularProgressIndicator(color: Colors.white, strokeWidth: 2.2))
                    : const Text('Gửi yêu cầu'),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _sectionTitle(String t) => Text(t, style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700, color: AppTheme.text));
}
