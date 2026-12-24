import 'package:flutter_test/flutter_test.dart';
import 'package:homeserve_flutter/models/service_request.dart';

// JSON đúng dạng server trả cho GET /yeu-cau/{id} khi đơn đã có thợ.
// diem_tb_tho, vi_do, kinh_do là cột NUMERIC nên server gửi dạng chuỗi.
void main() {
  test('đọc đơn đã có thợ, điểm và tọa độ dạng chuỗi', () {
    final r = ServiceRequest.fromJson({
      'id': 60,
      'khach_id': 4,
      'dich_vu_id': 2,
      'ten_dich_vu': 'Sửa ống nước',
      'mo_ta': 'Ống rò',
      'dia_chi': '12 Lê Lợi',
      'khu_vuc_id': 1,
      'ten_khu_vuc': 'Quận 1',
      'vi_do': '10.7769000',
      'kinh_do': '106.7009000',
      'trang_thai': 'DANG_LAM',
      'tho_id': 3,
      'ten_tho': 'Trần Văn Điện',
      'diem_tb_tho': '4.0',
      'so_viec_tho': 12,
    });
    expect(r.tho!.diemTb, 4.0);
    expect(r.lat, closeTo(10.7769, 1e-6));
    expect(r.lng, closeTo(106.7009, 1e-6));
  });

  test('vẫn đọc được khi là số thật hoặc không có', () {
    final r = ServiceRequest.fromJson({'id': 1, 'vi_do': 10.5, 'trang_thai': 'CHO_NHAN'});
    expect(r.lat, 10.5);
    expect(r.lng, isNull);
    expect(r.baoGia, isEmpty);
    expect(r.tongBaoGia, 0);
  });

  // Chép từ server demo 20/12 (đơn DANG_LAM của khach@): 2 dòng, 1 dòng vượt trần.
  test('đọc báo giá và cộng tổng', () {
    final r = ServiceRequest.fromJson({
      'id': 124,
      'trang_thai': 'DANG_LAM',
      'bao_gia': [
        {'id': 81, 'tho_id': 37, 'dich_vu_id': 5, 'hang_muc': 'Công sửa chập điện', 'so_luong': 1, 'don_gia': 200000, 'thanh_tien': 200000, 'vuot_tran': false, 'da_xem_xet': false},
        {'id': 82, 'tho_id': 37, 'dich_vu_id': 5, 'hang_muc': 'Vật tư thay thế', 'so_luong': 1, 'don_gia': 600000, 'thanh_tien': 600000, 'vuot_tran': true, 'da_xem_xet': false},
      ],
    });
    expect(r.baoGia.length, 2);
    expect(r.baoGia[1].vuotTran, isTrue);
    expect(r.tongBaoGia, 800000);
    expect(r.baoGia[0].loai, 'CONG_THO'); // dòng cũ không có loai → Công thợ
  });

  // Chép từ server ở máy 23/12 (đơn #124): hồ sơ thợ đa nghề + dòng báo giá có loại/đơn vị/ghi chú.
  test('đọc hồ sơ thợ và dòng báo giá chi tiết', () {
    final r = ServiceRequest.fromJson({
      'id': 124,
      'trang_thai': 'DANG_LAM',
      'ho_so_tho': {
        'nghe': [{'id': 1, 'ten': 'Điện'}, {'id': 3, 'ten': 'Máy lạnh'}],
        'kinh_nghiem_nam': 5,
        'gioi_thieu': 'Thợ điện dân dụng',
        'bang_cap': [
          {'id': 1, 'loai': 'BANG_CAP', 'ten': 'Trung cấp Điện công nghiệp', 'noi_cap': 'Trường trung cấp nghề', 'nam_cap': 2017, 'anh_url': null},
          {'id': 2, 'loai': 'CHUNG_CHI', 'ten': 'Chứng chỉ an toàn điện', 'noi_cap': null, 'nam_cap': null, 'anh_url': null},
        ],
      },
      'bao_gia': [
        {'id': 1, 'loai': 'VAT_TU', 'hang_muc': 'Aptomat 32A', 'so_luong': 1, 'don_vi': 'cái', 'don_gia': 180000, 'thanh_tien': 180000, 'ghi_chu': 'Hàng Panasonic', 'vuot_tran': false, 'da_xem_xet': false},
      ],
    });
    final hs = r.hoSoTho!;
    expect(hs.nghe, ['Điện', 'Máy lạnh']);
    expect(hs.kinhNghiemNam, 5);
    expect(hs.bangCap[0].dongPhu, 'Bằng cấp · Trường trung cấp nghề · 2017');
    expect(hs.bangCap[1].dongPhu, 'Chứng chỉ'); // ô trống thì bỏ
    expect(r.baoGia[0].loai, 'VAT_TU');
    expect(r.baoGia[0].donVi, 'cái');
    expect(r.baoGia[0].ghiChu, 'Hàng Panasonic');
    expect(ServiceRequest.fromJson({'id': 1, 'trang_thai': 'CHO_XU_LY'}).hoSoTho, isNull);
  });
}
