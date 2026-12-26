package com.example.core.settings

/** Font choices a note can use for its text boxes. */
enum class NoteFont(val label: String, val description: String) {
    SANS("Commissioner", "Clean modern sans"),
    SERIF("Crimson Pro", "Classic book serif"),
    MONO("Spline Mono", "Soft technical mono"),
    PLAYFAIR("Playfair Display", "High contrast editorial"),
    JAKARTA("Plus Jakarta Sans", "Friendly rounded sans"),
    JETBRAINS("JetBrains Mono", "Crisp coding mono"),
    FRAUNCES("Fraunces", "Expressive display serif")
}
