package com.licham.viet

/** Bảng tuổi xung 60 can chi (Lịch Vạn Niên), thứ tự từ Giáp Tý đến Quý Hợi. */
val TUOI_XUNG: List<String> = """
Mậu Ngọ, Nhâm Ngọ, Canh Dần, Canh Thân
Kỷ Mùi, Quý Mùi, Tân Mão, Tân Dậu
Giáp Thân, Nhâm Thân, Nhâm Tuất, Nhâm Thìn
Ất Dậu, Quý Dậu, Quý Tỵ, Quý Hợi
Canh Tuất, Bính Tuất
Tân Hợi, Đinh Hợi
Nhâm Tý, Bính Tý, Giáp Thân, Giáp Dần
Quý Sửu, Đinh Sửu, Ất Dậu, Ất Mão
Bính Dần, Canh Dần, Bính Thân
Đinh Mão, Tân Mão, Đinh Dậu
Nhâm Thìn, Canh Thìn, Canh Tuất
Quý Tỵ, Tân Tỵ, Tân Hợi
Canh Ngọ, Mậu Ngọ
Tân Mùi, Kỷ Mùi
Canh Thân, Giáp Thân
Tân Dậu, Ất Dậu
Giáp Tuất, Mậu Tuất, Giáp Thìn
Ất Hợi, Kỷ Hợi, Ất Tỵ
Giáp Tý, Canh Tý, Bính Tuất, Bính Thìn
Ất Sửu, Tân Sửu, Đinh Hợi, Đinh Tỵ
Mậu Dần, Bính Dần, Canh Ngọ, Canh Tý
Kỷ Mão, Đinh Mão, Tân Mùi, Tân Sửu
Mậu Thìn, Nhâm Thìn, Nhâm Ngọ, Nhâm Tý
Kỷ Tỵ, Quý Tỵ, Quý Mùi, Quý Sửu
Bính Ngọ, Giáp Ngọ
Đinh Mùi, Ất Mùi
Nhâm Thân, Mậu Thân, Giáp Tý, Giáp Ngọ
Quý Dậu, Kỷ Dậu, Ất Sửu, Ất Mùi
Bính Tuất, Giáp Tuất, Bính Dần
Đinh Hợi, Ất Hợi, Đinh Mão
Mậu Tý, Nhâm Tý, Canh Dần, Canh Thân
Kỷ Sửu, Quý Sửu, Tân Mão, Tân Dậu
Giáp Dần, Nhâm Dần, Nhâm Thân, Nhâm Tuất
Ất Mão, Quý Mão, Quý Dậu, Quý Hợi
Canh Thìn, Bính Thìn
Tân Tỵ, Đinh Tỵ
Nhâm Ngọ, Bính Ngọ, Giáp Thân, Giáp Dần
Quý Mùi, Đinh Mùi, Ất Dậu, Ất Mão
Canh Thân, Bính Thân, Bính Dần
Tân Dậu, Đinh Dậu, Đinh Mão
Nhâm Tuất, Canh Tuất, Canh Thìn
Quý Hợi, Tân Hợi, Tân Tỵ
Mậu Tý, Canh Tý
Kỷ Sửu, Tân Sửu
Canh Dần, Giáp Dần
Tân Mão, Ất Mão
Giáp Thìn, Mậu Thìn, Giáp Tuất
Ất Tỵ, Kỷ Tỵ, Ất Hợi
Giáp Ngọ, Canh Ngọ, Bính Tuất, Bính Thìn
Ất Mùi, Tân Mùi, Đinh Hợi, Đinh Tỵ
Mậu Thân, Bính Thân, Canh Ngọ, Canh Tý
Kỷ Dậu, Đinh Dậu, Tân Mùi, Tân Sửu
Mậu Tuất, Nhâm Tuất, Nhâm Ngọ, Nhâm Tý
Kỷ Hợi, Quý Hợi, Quý Mùi, Quý Sửu
Bính Tý, Giáp Tý
Đinh Sửu, Ất Sửu
Nhâm Dần, Mậu Dần, Giáp Tý, Giáp Ngọ
Quý Mão, Kỷ Mão, Ất Sửu, Ất Mùi
Bính Thìn, Giáp Thìn, Bính Thân, Bính Dần
Đinh Tỵ, Ất Tỵ, Đinh Dậu, Đinh Mão
""".trim().lines()

/** can 0..9 (Giáp..Quý), chi 0..11 (Tý..Hợi). */
fun tuoiXung(can: Int, chi: Int) = TUOI_XUNG[Math.floorMod(6 * can - 5 * chi, 60)]
