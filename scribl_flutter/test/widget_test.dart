import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';
import 'package:scribl_flutter/main.dart';

void main() {
  testWidgets('adds a note', (WidgetTester tester) async {
    await tester.pumpWidget(const ScriblFlutterApp());

    await tester.enterText(find.byType(TextField), 'New test note');
    await tester.tap(find.text('Add'));
    await tester.pump();

    expect(find.text('New test note'), findsOneWidget);
  });
}
