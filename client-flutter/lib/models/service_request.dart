import 'package:homeserve_flutter/models/quote.dart';
import 'package:homeserve_flutter/utils/constants.dart';

class WorkerSummary {
  final int id;
  final String hoTen;
  final String? anhDaiDien;
  final double diemTb;
  final int soViecDaLam;
  final String? khuVuc;
  WorkerSummary({
    required this.id,
    required this.hoTen,
    this.anhDaiDien,
    this.diemTb = 0,
    this.soViecDaLam = 0,
    this.khuVuc,
  });
  factory WorkerSummary.fromJson(Map<String, dynamic> j) => WorkerSummary(
        id: (j['id'] as num).toInt(),
        hoTen: j['ho_ten'] ?? j['hoTen'] ?? '',
        anhDaiDien: j['anh_dai_dien'] ?? j['anhDaiDien'],
        diemTb: _so(j['diem_tb'] ?? j['diemTb']) ?? 0,
        soViecDaLam: (j['so_viec_da_lam'] ?? j['soViecDaLam'] ?? 0) as int,
        khuVuc: j['khu_vuc'] ?? j['khuVuc'],
      );
}

// 1 bằng cấp / chứng chỉ / giấy phép của thợ
class BangCap {
  final String loai; // BANG_CAP / CHUNG_CHI / GIAY_PHEP
  final String ten;
  final String? noiCap;
  final int? namCap;
  final String? anhUrl;
  BangCap({required this.loai, required this.ten, this.noiCap, this.namCap, this.anhUrl});

  static const tenLoai = {'BANG_CAP': 'Bằng cấp', 'CHUNG_CHI': 'Chứng chỉ', 'GIAY_PHEP': 'Giấy phép'};

  // "Chứng chỉ · Trung tâm dạy nghề · 2021" (ô trống thì bỏ)
  String get dongPhu => [tenLoai[loai] ?? loai, if ((noiCap ?? '').isNotEmpty) noiCap!, if (namCap != null) '$namCap'].join(' · ');

  factory BangCap.fromJson(Map<String, dynamic> j) => BangCap(
        loai: (j['loai'] as String?) ?? 'CHUNG_CHI',
        ten: (j['ten'] as String?) ?? '',
        noiCap: j['noi_cap'] as String?,
        namCap: (j['nam_cap'] as num?)?.toInt(),
        anhUrl: j['anh_url'] as String?,
      );
}

// Hồ sơ nghề của thợ mà KHÁCH của đơn được xem (GET /yeu-cau/:id → ho_so_tho).
// Server không gửi giấy tờ tùy thân cho khách.
class HoSoThoKhach {
  final List<String> nghe; // thợ đa năng: nhiều nghề
  final int kinhNghiemNam;
  final String? gioiThieu;
  final List<BangCap> bangCap;
  HoSoThoKhach({this.nghe = const [], this.kinhNghiemNam = 0, this.gioiThieu, this.bangCap = const []});

  factory HoSoThoKhach.fromJson(Map<String, dynamic> j) => HoSoThoKhach(
        nghe: (j['nghe'] as List? ?? const []).whereType<Map>().map((n) => '${n['ten'] ?? ''}').where((t) => t.isNotEmpty).toList(),
        kinhNghiemNam: (j['kinh_nghiem_nam'] as num?)?.toInt() ?? 0,
        gioiThieu: j['gioi_thieu'] as String?,
        bangCap: (j['bang_cap'] as List? ?? const []).whereType<Map<String, dynamic>>().map(BangCap.fromJson).toList(),
      );
}

class ServiceRequest {
  final int id;
  final int khachId;
  final int? dichVuId;
  final String? tenDichVu;
  final String moTa;
  final List<String> hinhAnh;
  final String diaChi;
  final int? khuVucId;
  final String khuVuc;
  final double? lat;
  final double? lng;
  final String? thoiGianMongMuon;
  final String trangThai;
  final int? thoId;
  final WorkerSummary? tho;
  final String? thoiGianDuKienToi;
  final DateTime? createdAt;
  // Báo giá từng hạng mục của thợ (chỉ có trong GET /yeu-cau/:id; danh sách đơn thì rỗng)
  final List<QuoteLine> baoGia;
  // Hồ sơ nghề của thợ (chỉ có trong GET /yeu-cau/:id khi đơn đã có thợ)
  final HoSoThoKhach? hoSoTho;

  // Tổng tiền khách phải trả = tổng thành tiền các dòng báo giá
  int get tongBaoGia => baoGia.fold(0, (s, b) => s + b.thanhTien);

  ServiceRequest({
    required this.id,
    required this.khachId,
    this.dichVuId,
    this.tenDichVu,
    required this.moTa,
    this.hinhAnh = const [],
    required this.diaChi,
    this.khuVucId,
    required this.khuVuc,
    this.lat,
    this.lng,
    this.thoiGianMongMuon,
    required this.trangThai,
    this.thoId,
    this.tho,
    this.thoiGianDuKienToi,
    this.createdAt,
    this.baoGia = const [],
    this.hoSoTho,
  });

  factory ServiceRequest.fromJson(Map<String, dynamic> j) {
    // Server trả ảnh dạng chuỗi đơn (anh_url). Giữ tương thích với dữ liệu cũ (hinh_anh mảng).
    final rawAnh = j['anh_url'] ?? j['anhUrl'] ?? j['hinh_anh'] ?? j['hinhAnh'];
    final List<String> hinhAnh;
    if (rawAnh is List) {
      hinhAnh = rawAnh.whereType<String>().toList();
    } else if (rawAnh is String && rawAnh.isNotEmpty) {
      hinhAnh = [rawAnh];
    } else {
      hinhAnh = const [];
    }

    // Server trả thông tin thợ nằm phẳng (tho_id, ten_tho, ...), không lồng object.
    final thoId = (j['tho_id'] ?? j['thoId']) as int?;
    WorkerSummary? tho;
    if (j['tho'] is Map) {
      tho = WorkerSummary.fromJson(j['tho'] as Map<String, dynamic>);
    } else if (thoId != null) {
      tho = WorkerSummary(
        id: thoId,
        hoTen: (j['ten_tho'] ?? j['tenTho'] ?? '') as String,
        anhDaiDien: (j['anh_tho'] ?? j['anhTho']) as String?,
        diemTb: _so(j['diem_tb_tho'] ?? j['diemTbTho']) ?? 0,
        soViecDaLam: (j['so_viec_tho'] ?? j['soViecTho'] ?? 0) as int,
      );
    }

    final createdRaw = j['tao_luc'] ?? j['created_at'] ?? j['createdAt'];

    return ServiceRequest(
      id: (j['id'] as num).toInt(),
      khachId: (j['khach_id'] ?? j['khachId'] ?? 0) as int,
      dichVuId: (j['dich_vu_id'] ?? j['dichVuId']) as int?,
      tenDichVu: j['ten_dich_vu'] ?? j['tenDichVu'],
      moTa: j['mo_ta'] ?? j['moTa'] ?? '',
      hinhAnh: hinhAnh,
      diaChi: j['dia_chi'] ?? j['diaChi'] ?? '',
      khuVucId: (j['khu_vuc_id'] ?? j['khuVucId']) as int?,
      khuVuc: (j['ten_khu_vuc'] ?? j['khu_vuc'] ?? j['khuVuc'] ?? '') as String,
      lat: _so(j['vi_do'] ?? j['lat']),
      lng: _so(j['kinh_do'] ?? j['lng']),
      thoiGianMongMuon: j['thoi_gian_mong_muon'] ?? j['thoiGianMongMuon'],
      trangThai: j['trang_thai'] ?? j['trangThai'] ?? AppConstants.stChoNhan,
      thoId: thoId,
      tho: tho,
      thoiGianDuKienToi: j['thoi_gian_du_kien_toi'] ?? j['thoiGianDuKienToi'],
      createdAt: createdRaw != null ? DateTime.tryParse(createdRaw.toString()) : null,
      baoGia: (j['bao_gia'] as List? ?? const [])
          .map((b) => QuoteLine.fromJson(b as Map<String, dynamic>))
          .toList(),
      hoSoTho: j['ho_so_tho'] is Map<String, dynamic> ? HoSoThoKhach.fromJson(j['ho_so_tho'] as Map<String, dynamic>) : null,
    );
  }

  String get statusLabel => AppConstants.statusLabel(trangThai);
}

// Cột NUMERIC của Postgres (diem_tb, vi_do, kinh_do) được server trả về dạng CHUỖI, vd "4.0".
// Gọi .toDouble() trên chuỗi sẽ văng NoSuchMethodError → đọc được cả số lẫn chuỗi; không đọc được thì null.
double? _so(dynamic v) => v is num ? v.toDouble() : double.tryParse('${v ?? ''}');