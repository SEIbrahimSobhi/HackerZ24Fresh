package com.example.hackerz24.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hackerz24.R
import com.example.hackerz24.ui.Screen

data class DrawerEntry(
    val screen: Screen,
    val icon: ImageVector,
    val hint: String? = null
)

val drawerEntries = listOf(
    DrawerEntry(Screen.Browser, Icons.Outlined.Public, "المتصفح الداخلي"),
    DrawerEntry(Screen.Sessions, Icons.Outlined.Devices, "كل ما تم التقاطه"),
    DrawerEntry(Screen.Vpn, Icons.Outlined.Shield, "VPN + وكيل محلي"),
    DrawerEntry(Screen.Certificate, Icons.Outlined.VerifiedUser, "الشهادة المحلية"),
    DrawerEntry(Screen.Guide, Icons.Outlined.MenuBook, "خطوات الاستخدام"),
    DrawerEntry(Screen.ColorOsGuide, Icons.Outlined.PhoneAndroid, "Oppo A78 / ColorOS"),
    DrawerEntry(Screen.Settings, Icons.Outlined.Settings),
    DrawerEntry(Screen.Logs, Icons.Outlined.Article),
    DrawerEntry(Screen.About, Icons.Outlined.Info)
)

@Composable
fun DrawerContent(
    current: Screen,
    running: Boolean,
    vpnActive: Boolean,
    sessionCount: Int,
    onSelect: (Screen) -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(horizontal = 12.dp, vertical = 18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.app_icon),
                contentDescription = "Hacker Z24",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    "Hacker Z24",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "student.metmans.edu.eg",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Pill(
                if (running) "الالتقاط يعمل" else "الالتقاط متوقف",
                if (running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (vpnActive) Pill("VPN نشط", MaterialTheme.colorScheme.secondary)
            if (sessionCount > 0) Pill("$sessionCount جلسة", MaterialTheme.colorScheme.tertiary)
        }
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(10.dp))

        drawerEntries.forEach { entry ->
            NavigationDrawerItem(
                label = {
                    Column {
                        Text(entry.screen.title, fontWeight = FontWeight.SemiBold)
                        if (entry.hint != null) {
                            Text(
                                entry.hint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                icon = { Icon(entry.icon, contentDescription = null) },
                selected = entry.screen == current,
                onClick = { onSelect(entry.screen) },
                shape = RoundedCornerShape(14.dp),
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    unselectedContainerColor = androidx.compose.ui.graphics.Color.Transparent
                ),
                modifier = Modifier.padding(vertical = 1.dp)
            )
        }

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(14.dp)
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(9.dp))
            Text(
                "محلي بالكامل — لا يُرسل أي شيء خارج جهازك",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
