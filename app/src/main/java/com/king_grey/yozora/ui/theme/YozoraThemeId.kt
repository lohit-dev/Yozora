package com.king_grey.yozora.ui.theme

enum class YozoraThemeId(val label: String, val note: String) {
    Black("Neutral black", "Pure black, the default"),
    Midnight("Midnight", "Deep blue-black"),
    Dusk("Dusk", "Warm plum-black"),
    Forest("Forest", "Green-black, easy on the eyes"),
    Ember("Ember", "Warm brown-black"),
}

fun YozoraThemeId.colors(): YozoraColors = when (this) {
    YozoraThemeId.Black -> YozoraPalettes.Black
    YozoraThemeId.Midnight -> YozoraPalettes.Midnight
    YozoraThemeId.Dusk -> YozoraPalettes.Dusk
    YozoraThemeId.Forest -> YozoraPalettes.Forest
    YozoraThemeId.Ember -> YozoraPalettes.Ember
}
