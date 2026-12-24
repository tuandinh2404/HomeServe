import 'dart:convert';
import 'dart:developer' as developer;
import 'dart:io';
import 'package:http/http.dart' as http;
import '../models/khu_vuc.dart';
import '../models/service.dart';
import '../models/service_request.dart';
import '../models/user.dart';
import '../utils/constants.dart';
import 'mock_data.dart';

class ApiException implements Exception {
  final String message;
  final String? truong;
  ApiException(this.message, {this.truong});
  @override
  String toString() => message;
}

/// Lớp truy cập API. Mặc định dùng dữ liệu mẫu (mock) để UI chạy được
/// ngay cả khi backend chưa deploy. Đặt [useMock] = false để gọi backend thật.
class ApiService {
  // Công tắc dữ liệu giả theo từng nhóm API. Nhóm nào backend đã làm xong thì đặt false.
  static bool mockAuth = false;     // đăng nhập, đăng ký, /auth/toi: server đã có
  static bool mockDanhMuc = false;  // danh mục, dịch vụ, bảng giá: server đã có
  static bool mockYeuCau = false;   // yêu cầu: dùng API thật
  static String baseUrl = AppConstants.apiBaseUrl;
  static String? token;

  static Map<String, String> _headers() => {
        'Content-Type': 'application/json',
        if (token != null) 'Authorization': 'Bearer $token',
      };

  // ---------- Auth ----------
  static Future<User> login(String email, String matKhau) async {
    if (mockAuth) {
      await Future.delayed(const Duration(milliseconds: 600));
      if (email.isEmpty || matKhau.length < 6) {
        throw Exception('Email hoặc mật khẩu không đúng');
      }
      token = 'mock-token';
      return MockData.demoUser;
    }
    final res = await http.post(
      Uri.parse('$baseUrl/auth/dang-nhap'),
      headers: _headers(),
      body: jsonEncode({'email': email, 'mat_khau': matKhau}),
    );
    if (res.statusCode != 200) throw Exception(_err(res));
    final j = _data(res);
    token = j['token'];
    return User.fromJson(j['nguoi_dung']);
  }

  static Future<User> register(String email, String matKhau, String hoTen, String sdt) async {
    if (mockAuth) {
      await Future.delayed(const Duration(milliseconds: 600));
      return User(id: 99, email: email, hoTen: hoTen, sdt: sdt, vaiTro: 'KHACH');
    }
    final res = await http.post(
      Uri.parse('$baseUrl/auth/dang-ky'),
      headers: _headers(),
      body: jsonEncode({'email': email, 'mat_khau': matKhau, 'ho_ten': hoTen, 'sdt': sdt}),
    );
    if (res.statusCode != 201) throw Exception(_err(res));
    return User.fromJson(_data(res));
  }

  static Future<User?> me() async {
    if (mockAuth) {
      await Future.delayed(const Duration(milliseconds: 300));
      return MockData.demoUser;
    }
    if (token == null) return null;
    final res = await http.get(Uri.parse('$baseUrl/auth/toi'), headers: _headers());
    if (res.statusCode != 200) return null;
    return User.fromJson(_data(res));
  }

  // ---------- Danh mục / dịch vụ ----------
  static Future<List<ServiceCategory>> categories() async {
    if (mockDanhMuc) {
      await Future.delayed(const Duration(milliseconds: 400));
      return MockData.categories;
    }
    final res = await http.get(Uri.parse('$baseUrl/danh-muc-dv'));
    if (res.statusCode != 200) throw Exception(_err(res));
    final list = _data(res) as List;
    return list.map((e) => ServiceCategory.fromJson(e)).toList();
  }

  static Future<List<Service>> services({int? danhMucId}) async {
    if (mockDanhMuc) {
      await Future.delayed(const Duration(milliseconds: 400));
      if (danhMucId == null) return MockData.services;
      return MockData.services.where((s) => s.danhMucId == danhMucId).toList();
    }
    final uri = Uri.parse('$baseUrl/dich-vu').replace(
      queryParameters: danhMucId != null ? {'danhMucId': '$danhMucId'} : null,
    );
    final res = await http.get(uri);
    if (res.statusCode != 200) throw Exception(_err(res));
    final list = _data(res) as List;
    return list.map((e) => Service.fromJson(e)).toList();
  }

  static Future<Service> serviceDetail(int id) async {
    if (mockDanhMuc) {
      await Future.delayed(const Duration(milliseconds: 300));
      return MockData.services.firstWhere((s) => s.id == id);
    }
    final res = await http.get(Uri.parse('$baseUrl/dich-vu/$id/bang-gia'));
    if (res.statusCode != 200) throw Exception(_err(res));
    return Service.fromJson(_data(res));
  }

  // ---------- Khu vực ----------
  static Future<List<KhuVuc>> khuVucs() async {
    final res = await http.get(Uri.parse('$baseUrl/khu-vuc'));
    if (res.statusCode != 200) throw Exception(_err(res));
    final list = _data(res) as List;
    return list.map((e) => KhuVuc.fromJson(e as Map<String, dynamic>)).toList();
  }

  // ---------- Tải ảnh ----------
  static Future<String> uploadImage(String filePath) async {
    final bytes = await File(filePath).readAsBytes();
    final res = await http.post(
      Uri.parse('$baseUrl/tai-len'),
      headers: {
        'Content-Type': 'image/jpeg',
        if (token != null) 'Authorization': 'Bearer $token',
      },
      body: bytes,
    );
    if (res.statusCode != 201) throw _apiException(res);
    final j = _data(res) as Map<String, dynamic>;
    return j['url'] as String;
  }

  // ---------- Yêu cầu ----------
  static final List<ServiceRequest> _mockRequests = [];
  static int _nextReqId = 1000;

  static Future<ServiceRequest> createRequest({
    required int dichVuId,
    required int khuVucId,
    required String moTa,
    required String diaChi,
    required String thoiGianMongMuon,
    String? anhUrl,
    double? viDo,
    double? kinhDo,
  }) async {
    if (mockYeuCau) {
      await Future.delayed(const Duration(milliseconds: 700));
      final sv = MockData.services.firstWhere((s) => s.id == dichVuId);
      final r = ServiceRequest(
        id: _nextReqId++,
        khachId: MockData.demoUser.id,
        dichVuId: dichVuId,
        tenDichVu: sv.ten,
        moTa: moTa,
        hinhAnh: anhUrl != null && anhUrl.isNotEmpty ? [anhUrl] : const [],
        diaChi: diaChi,
        khuVucId: khuVucId,
        khuVuc: '',
        lat: viDo,
        lng: kinhDo,
        thoiGianMongMuon: thoiGianMongMuon,
        trangThai: AppConstants.stChoNhan,
        createdAt: DateTime.now(),
      );
      _mockRequests.insert(0, r);
      return r;
    }
    final body = <String, dynamic>{
      'dich_vu_id': dichVuId,
      'khu_vuc_id': khuVucId,
      'mo_ta': moTa,
      'dia_chi': diaChi,
      'thoi_gian_mong_muon': thoiGianMongMuon,
      if (anhUrl != null && anhUrl.isNotEmpty) 'anh_url': anhUrl,
      if (viDo != null && kinhDo != null) 'vi_do': viDo,
      if (viDo != null && kinhDo != null) 'kinh_do': kinhDo,
    };
    final res = await http.post(
      Uri.parse('$baseUrl/yeu-cau'),
      headers: _headers(),
      body: jsonEncode(body),
    );
    if (res.statusCode != 201) throw _apiException(res);
    return ServiceRequest.fromJson(_data(res) as Map<String, dynamic>);
  }

  static Future<List<ServiceRequest>> myRequests() async {
    if (mockYeuCau) {
      await Future.delayed(const Duration(milliseconds: 400));
      return List.of(_mockRequests);
    }
    final res = await http.get(Uri.parse('$baseUrl/yeu-cau/cua-toi'), headers: _headers());
    if (res.statusCode != 200) throw Exception(_err(res));
    final list = _data(res) as List;
    return list.map((e) => ServiceRequest.fromJson(e)).toList();
  }

  static Future<ServiceRequest> requestDetail(int id) async {
    if (mockYeuCau) {
      await Future.delayed(const Duration(milliseconds: 300));
      return _mockRequests.firstWhere((r) => r.id == id,
          orElse: () => ServiceRequest(
                id: id,
                khachId: MockData.demoUser.id,
                moTa: 'Yêu cầu #$id',
                diaChi: '—',
                khuVuc: '—',
                trangThai: AppConstants.stChoNhan,
              ));
    }
    final res = await http.get(Uri.parse('$baseUrl/yeu-cau/$id'), headers: _headers());
    if (res.statusCode != 200) throw Exception(_err(res));
    return ServiceRequest.fromJson(_data(res));
  }

  static Future<void> cancelRequest(int id) async {
    if (mockYeuCau) {
      await Future.delayed(const Duration(milliseconds: 400));
      final idx = _mockRequests.indexWhere((r) => r.id == id);
      if (idx >= 0) {
        final r = _mockRequests[idx];
        _mockRequests[idx] = ServiceRequest(
          id: r.id,
          khachId: r.khachId,
          dichVuId: r.dichVuId,
          tenDichVu: r.tenDichVu,
          moTa: r.moTa,
          hinhAnh: r.hinhAnh,
          diaChi: r.diaChi,
          khuVuc: r.khuVuc,
          lat: r.lat,
          lng: r.lng,
          thoiGianMongMuon: r.thoiGianMongMuon,
          trangThai: AppConstants.stHuy,
          tho: r.tho,
          thoiGianDuKienToi: r.thoiGianDuKienToi,
          createdAt: r.createdAt,
        );
      }
      return;
    }
    final res = await http.patch(Uri.parse('$baseUrl/yeu-cau/$id/huy'), headers: _headers());
    if (res.statusCode != 200) throw Exception(_err(res));
  }



  static Future<void> pay({required int yeuCauId, required String hinhThuc}) async {
    final res = await http.post(
      Uri.parse('$baseUrl/thanh-toan'),
      headers: _headers(),
      body: jsonEncode({'yeu_cau_id': yeuCauId, 'hinh_thuc': hinhThuc}),
    );
    if (res.statusCode != 201 && res.statusCode != 200) throw _apiException(res);
  }

  // Đánh giá thợ sau khi đơn HOAN_TAT. Server tự biết thợ nào, không cần gửi id thợ.
  // Lỗi hay gặp: 409 "Bạn đã đánh giá yêu cầu này rồi".
  static Future<void> rate({required int yeuCauId, required int soSao, String? noiDung}) async {
    final res = await http.post(
      Uri.parse('$baseUrl/danh-gia'),
      headers: _headers(),
      body: jsonEncode({'yeu_cau_id': yeuCauId, 'so_sao': soSao, 'noi_dung': noiDung}),
    );
    if (res.statusCode != 201) throw _apiException(res);
  }

  // Gửi khiếu nại. loai: GIA_VUOT_TRAN | CHAT_LUONG | THAI_DO | KHAC. Đơn phải đã có thợ nhận.
  static Future<void> complain({required int yeuCauId, required String loai, required String noiDung}) async {
    final res = await http.post(
      Uri.parse('$baseUrl/khieu-nai'),
      headers: _headers(),
      body: jsonEncode({'yeu_cau_id': yeuCauId, 'loai': loai, 'noi_dung': noiDung}),
    );
    if (res.statusCode != 201) throw _apiException(res);
  }

  // Server trả { status, data }. Hàm này lấy phần data để các hàm trên đọc như cũ.
  // Nếu server cũ (không có data) thì trả nguyên kết quả.
  static dynamic _data(http.Response res) {
    final j = jsonDecode(res.body);
    if (j is Map<String, dynamic> && j.containsKey('data')) return j['data'];
    return j;
  }

  static ApiException _apiException(http.Response res) {
    // Mọi lỗi API đều đi qua đây: ghi 1 dòng log với TAG nhóm để dò lỗi (xem bằng flutter logs / DevTools)
    developer.log('${res.request?.method} ${res.request?.url.path} -> ${res.statusCode}: ${res.body}', name: AppConstants.logTag);
    try {
      final j = jsonDecode(res.body);
      if (j is Map<String, dynamic>) {
        return ApiException(
          (j['loi'] ?? 'Lỗi ${res.statusCode}').toString(),
          truong: j['truong'] as String?,
        );
      }
      return ApiException('Lỗi ${res.statusCode}');
    } catch (_) {
      return ApiException('Lỗi ${res.statusCode}');
    }
  }

  static String _err(http.Response res) => _apiException(res).message;
}