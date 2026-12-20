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
  });
}
