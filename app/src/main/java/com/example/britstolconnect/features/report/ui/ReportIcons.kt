package com.example.britstolconnect.features.report.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import com.example.britstolconnect.features.report.model.ReportCategory
import com.example.britstolconnect.features.report.model.ReportStatus

/** Icons this feature needs that are not in the small built-in Material set. */
object ReportIcons {
    val Camera = icon(
        "Camera",
        "M9,2 L7.2,4 H4 C2.9,4 2,4.9 2,6 V18 C2,19.1 2.9,20 4,20 H20 C21.1,20 22,19.1 22,18 V6 " +
            "C22,4.9 21.1,4 20,4 H16.8 L15,2 Z " +
            "M12,7 A5,5 0 1,1 12,17 A5,5 0 1,1 12,7 Z M12,9 A3,3 0 1,0 12,15 A3,3 0 1,0 12,9 Z"
    )
    val MyLocation = icon(
        "MyLocation",
        "M12,8 A4,4 0 1,1 12,16 A4,4 0 1,1 12,8 Z " +
            "M12,3 A9,9 0 1,1 12,21 A9,9 0 1,1 12,3 Z M12,5 A7,7 0 1,0 12,19 A7,7 0 1,0 12,5 Z " +
            "M11,1 H13 V3 H11 Z M11,21 H13 V23 H11 Z M1,11 H3 V13 H1 Z M21,11 H23 V13 H21 Z"
    )
    val Gallery = icon(
        "Gallery",
        "M5,3 H19 C20.1,3 21,3.9 21,5 V19 C21,20.1 20.1,21 19,21 H5 C3.9,21 3,20.1 3,19 V5 " +
            "C3,3.9 3.9,3 5,3 Z M8.5,13.5 L5,18 H19 L14.5,12 L11,16.5 Z"
    )
    val Road = icon(
        "Road",
        "M8,3 L2,21 H22 L16,3 Z M11.2,5 H12.8 V8 H11.2 Z M11,10.5 H13 V14 H11 Z M10.8,16.5 H13.2 V20 H10.8 Z"
    )
    val Streetlight = icon(
        "Streetlight",
        "M4,22 V6 C4,3.8 5.8,2 8,2 H13 C15.2,2 17,3.8 17,6 V7 H15 V6 C15,4.9 14.1,4 13,4 H8 " +
            "C6.9,4 6,4.9 6,6 V22 Z M12,8 H20 L21,11 H11 Z " +
            "M12.4,13 L11,17 H12.7 L14,13 Z M15.2,13 V18 H16.8 V13 Z M18,13 L19.3,17 H21 L19.6,13 Z"
    )
    val SprayCan = icon(
        "SprayCan",
        "M6,9 H14 C15.1,9 16,9.9 16,11 V22 H4 V11 C4,9.9 4.9,9 6,9 Z M7,13 V18 H13 V13 Z " +
            "M7,4 H13 V7.5 H7 Z M15,4.5 H17 V6.5 H15 Z M18.5,2.5 H20.5 V4.5 H18.5 Z M18.5,6.5 H20.5 V8.5 H18.5 Z"
    )
}

// EvenOdd means shapes drawn inside other shapes become holes.
private fun icon(name: String, path: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(path),
        pathFillType = PathFillType.EvenOdd,
        fill = SolidColor(Color.Black)
    ).build()

val ReportCategory.icon: ImageVector
    get() = when (this) {
        ReportCategory.POTHOLE -> ReportIcons.Road
        ReportCategory.LITTER -> Icons.Filled.Delete
        ReportCategory.STREETLIGHT -> ReportIcons.Streetlight
        ReportCategory.GRAFFITI -> ReportIcons.SprayCan
        ReportCategory.OTHER -> Icons.Filled.Info
    }

val ReportStatus.icon: ImageVector
    get() = when (this) {
        ReportStatus.SUBMITTED -> Icons.AutoMirrored.Filled.Send
        ReportStatus.IN_PROGRESS -> Icons.Filled.Build
        ReportStatus.RESOLVED -> Icons.Filled.CheckCircle
    }
