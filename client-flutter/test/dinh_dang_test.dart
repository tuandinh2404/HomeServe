import 'package:flutter_test/flutter_test.dart';
import 'package:homeserve_flutter/utils/dinh_dang.dart';

void main() {
  test('tìm không dấu, đủ từ là khớp', () {
    expect(DinhDang.khop('Thông tắc cống, lavabo', 'thong cong'), isTrue);
    expect(DinhDang.khop('Sửa máy giặt không vắt', 'MAY GIAT'), isTrue);
    expect(DinhDang.khop('Thay ổ cắm', '  '), isTrue);
    expect(DinhDang.khop('Thay ổ cắm', 'quat'), isFalse);
  });

  test('tiền, số phiếu, địa chỉ', () {
    expect(DinhDang.tien(200000), '200.000 đ');
    expect(DinhDang.soPhieu(126), 'Số 000126');
    expect(DinhDang.diaChi('12 Lê Lợi, Quận 1', 'Quận 1'), '12 Lê Lợi, Quận 1');
    expect(DinhDang.diaChi('12 Lê Lợi', 'Quận 1'), '12 Lê Lợi, Quận 1');
  });
}
