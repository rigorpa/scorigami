package com.scorigami.wear.ui.theme

import androidx.compose.ui.graphics.Color

// Yellow hole number on the scorecard
val HoleNumberColor = Color(0xFFFFD60A)

// Grey highlight for the currently selected hole in the hole-jump picker (matches phone)
val HoleJumpSelectedColor = Color(0xFF7A7A7A)

// Dark grey used for score buttons (−/+), Enter/Next Hole chip, and non-current hole cells
val WearButtonBackground = Color(0xFF2A2A2A)

// Amber dot on holes with missing scores in the hole-jump picker
val IncompleteHoleDotColor = Color(0xFFFFB300)

// Primary content color on dark surfaces — text/icons (mirrors phone AppColors)
val ContentWhite = Color.White

// Score colors vs par
val ScoreUnderParColor = Color(0xFF81C784)   // green — under par
val ScoreOverParColor = Color.Red            // red — over par, and the active OB stat counter
// at par and unscored use ContentWhite

// OB / C1x stat counter while no count is entered — light grey so it stays readable on the
// black OLED background (WearButtonBackground was near-invisible as text)
val StatUnsetColor = Color(0xFF9E9E9E)

// C1x stat counter once a count is entered — orange, distinct from the OB red (matches phone)
val C1xActiveColor = Color(0xFFFF9800)

// C2 (made circle-2 putt) marker once set — green (matches phone)
val C2ActiveColor = ScoreUnderParColor
val MmActiveColor = Color(0xFFBA68C8)   // purple — missed mandatory, distinct from OB red (matches phone)
