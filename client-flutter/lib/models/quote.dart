// Loại dòng báo giá, theo thứ tự hiện trên phiếu
const loaiDongBaoGia = {'VAT_TU': 'Vật tư', 'CONG_THO': 'Công thợ', 'PHI_KHAC': 'Phí khác'};

class QuoteLine {
  final int id;
  final String loai; // VAT_TU / CONG_THO / PHI_KHAC (dòng cũ không có → CONG_THO, giống server)
  final String hangMuc;
  final int soLuong;
  final String? donVi;
  final int donGia;
  final String? ghiChu;
  final bool vuotTran;
  final bool daXemXet;
  QuoteLine({
    required this.id,
    this.loai = 'CONG_THO',
    required this.hangMuc,
    required this.soLuong,
    this.donVi,
    required this.donGia,
    this.ghiChu,
    this.vuotTran = false,
    this.daXemXet = false,
  });
  int get thanhTien => soLuong * donGia;
  factory QuoteLine.fromJson(Map<String, dynamic> j) => QuoteLine(
        id: (j['id'] as num).toInt(),
        loai: (j['loai'] as String?) ?? 'CONG_THO',
        donVi: j['don_vi'] ?? j['donVi'],
        ghiChu: j['ghi_chu'] ?? j['ghiChu'],
        hangMuc: j['hang_muc'] ?? j['hangMuc'] ?? '',
        soLuong: (j['so_luong'] ?? j['soLuong'] ?? 1) as int,
        donGia: (j['don_gia'] ?? j['donGia'] ?? 0) as int,
        vuotTran: (j['vuot_tran'] ?? j['vuotTran'] ?? false) as bool,
        daXemXet: (j['da_xem_xet'] ?? j['daXemXet'] ?? false) as bool,
      );
}

class Review {
  final int id;
  final int nguoiDanhGiaId;
  final int nguoiDuocDanhGiaId;
  final int soSao;
  final String? nhanXet;
  Review({
    required this.id,
    required this.nguoiDanhGiaId,
    required this.nguoiDuocDanhGiaId,
    required this.soSao,
    this.nhanXet,
  });
  factory Review.fromJson(Map<String, dynamic> j) => Review(
        id: (j['id'] as num).toInt(),
        nguoiDanhGiaId: (j['nguoi_danh_gia_id'] ?? j['nguoiDanhGiaId'] ?? 0) as int,
        nguoiDuocDanhGiaId: (j['nguoi_duoc_danh_gia_id'] ?? j['nguoiDuocDanhGiaId'] ?? 0) as int,
        soSao: (j['so_sao'] ?? j['soSao'] ?? 0) as int,
        nhanXet: j['nhan_xet'] ?? j['nhanXet'],
      );
}