import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:homeserve_flutter/app.dart';

void main() {
  testWidgets('App builds', (WidgetTester tester) async {
    await tester.pumpWidget(const HomeServeApp());
    await tester.pump(const Duration(seconds: 1)); // qua hẳn 700ms của màn chờ
    expect(find.byType(MaterialApp), findsOneWidget);
  });
}