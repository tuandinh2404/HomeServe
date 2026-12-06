class KhuVuc {
  final int id;
  final String ten;

  KhuVuc({required this.id, required this.ten});

  factory KhuVuc.fromJson(Map<String, dynamic> j) => KhuVuc(
        id: (j['id'] as num).toInt(),
        ten: (j['ten'] ?? '') as String,
      );
}
