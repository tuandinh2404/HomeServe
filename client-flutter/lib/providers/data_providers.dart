import 'package:flutter/foundation.dart';
import '../models/service.dart';
import '../models/service_request.dart';
import '../services/api_service.dart';

class ServiceProvider extends ChangeNotifier {
  List<ServiceCategory> categories = [];
  List<Service> services = [];
  bool loading = false;
  String? error;

  Future<void> loadCategories() async {
    loading = true;
    error = null;
    notifyListeners();
    try {
      categories = await ApiService.categories();
    } catch (e) {
      error = e.toString();
    } finally {
      loading = false;
      notifyListeners();
    }
  }

  Future<void> loadServices({int? danhMucId}) async {
    loading = true;
    error = null;
    notifyListeners();
    try {
      services = await ApiService.services(danhMucId: danhMucId);
    } catch (e) {
      error = e.toString();
    } finally {
      loading = false;
      notifyListeners();
    }
  }
}

class RequestProvider extends ChangeNotifier {
  List<ServiceRequest> requests = [];
  bool loading = false;
  String? error;

  Future<void> load() async {
    loading = true;
    error = null;
    notifyListeners();
    try {
      requests = await ApiService.myRequests();
    } catch (e) {
      error = e.toString();
    } finally {
      loading = false;
      notifyListeners();
    }
  }

  // Đăng xuất: bỏ đơn của tài khoản cũ để người đăng nhập sau không thấy
  void xoa() {
    requests = [];
    error = null;
    notifyListeners();
  }

  Future<ServiceRequest> create({
    required int dichVuId,
    required int khuVucId,
    required String moTa,
    required String diaChi,
    required String thoiGianMongMuon,
    String? anhUrl,
    double? viDo,
    double? kinhDo,
  }) async {
    final r = await ApiService.createRequest(
      dichVuId: dichVuId,
      khuVucId: khuVucId,
      moTa: moTa,
      diaChi: diaChi,
      thoiGianMongMuon: thoiGianMongMuon,
      anhUrl: anhUrl,
      viDo: viDo,
      kinhDo: kinhDo,
    );
    requests.insert(0, r);
    notifyListeners();
    return r;
  }

  Future<void> cancel(int id) async {
    await ApiService.cancelRequest(id);
    final idx = requests.indexWhere((r) => r.id == id);
    if (idx >= 0) {
      final r = requests[idx];
      requests[idx] = ServiceRequest(
        id: r.id,
        khachId: r.khachId,
        dichVuId: r.dichVuId,
        tenDichVu: r.tenDichVu,
        moTa: r.moTa,
        hinhAnh: r.hinhAnh,
        diaChi: r.diaChi,
        khuVucId: r.khuVucId,
        khuVuc: r.khuVuc,
        lat: r.lat,
        lng: r.lng,
        thoiGianMongMuon: r.thoiGianMongMuon,
        trangThai: 'HUY',
        thoId: r.thoId,
        tho: r.tho,
        thoiGianDuKienToi: r.thoiGianDuKienToi,
        createdAt: r.createdAt,
      );
      notifyListeners();
    }
  }
}