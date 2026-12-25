package com.krish.canopy.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Restrained radii (v2 de-slop). The old 24dp-everything card made every
// surface look like the same soft blob; hierarchy now comes from type,
// spacing and flat fills, not corner radius. Pills stay only where the
// shape means something: primary actions and selectable chips.
val CanopyShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

/** Default content card. Flat fill + hairline border, no shadow. */
val CardShape = RoundedCornerShape(16.dp)

/** The one forest hero surface a screen is allowed. Slightly softer. */
val HeroShape = RoundedCornerShape(20.dp)

/** Primary actions and chips only. */
val PillShape = RoundedCornerShape(999.dp)
