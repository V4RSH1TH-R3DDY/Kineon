// The guardian's History and Info tabs. Twins of KineonGuardian HistoryTab.swift and InfoTab.swift: the same
// sections and the same wording, so a guardian on Android reads what a guardian on iPhone reads.
package com.kineon.tremortrack.ui.guardian

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.kineon.tremorkit.AccountRole
import com.kineon.tremorkit.EmergencyState
import com.kineon.tremorkit.GuardianText
import com.kineon.tremortrack.AppModel
import com.kineon.tremortrack.GuardianProfile
import com.kineon.tremortrack.ui.*
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** The guardian's name for the patient, else their patient ID. */
internal fun patientName(model: AppModel): String =
    model.guardianProfile?.patientName?.takeIf { it.isNotBlank() } ?: model.serverSession.patientId ?: "your patient"

// --- History

/** Today and the last 14 days (the shared daily cards), then past emergencies with how each ended. */
@Composable
internal fun GuardianHistoryTab(model: AppModel) {
    val session = model.serverSession
    LaunchedEffect(session.token, session.patientId) {
        while (isActive && session.signedIn) {
            session.loadEmergencies()
            delay(30_000)
        }
    }
    if (!session.signedIn || session.patientId == null) {
        KCard {
            CardHeader("History", Icons.Filled.Shield, Kc.Indigo)
            Text("Sign in on the Now tab and link your patient with their invite code to see their history.", color = secondaryText)
        }
        return
    }
    DailySummaryCards(model, AccountRole.GUARDIAN)
    EmergencyHistoryCard(model)
}

private val emergencyWhen: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM, h:mm a")

@Composable
private fun EmergencyHistoryCard(model: AppModel) {
    val list = model.serverSession.emergencyHistory
    val name = patientName(model)
    val today = LocalDate.now()
    val todayCount = list.count { !it.simulated && it.startedAt.atZone(ZoneId.systemDefault()).toLocalDate() == today }
    KCard {
        CardHeader("Emergencies", Icons.Filled.Warning, Kc.Red,
            detail = if (list.isEmpty()) null else "${list.size} · $todayCount real today")
        if (list.isEmpty()) {
            Text("None so far.", color = secondaryText)
            return@KCard
        }
        val shown = list.take(10)
        shown.forEachIndexed { i, e ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(emergencyWhen.format(e.startedAt.atZone(ZoneId.systemDefault())), fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f))
                    if (e.simulated) Badge("SIMULATED", Kc.Orange)
                    val dot = when (e.state) { EmergencyState.OPEN -> Kc.Red; EmergencyState.CONFIRMED -> Kc.Orange; else -> Kc.Green }
                    Box(Modifier.size(8.dp).background(dot, CircleShape))
                }
                Text(GuardianText.outcome(e, name))
                Text(GuardianText.measures(e), color = secondaryText, style = MaterialTheme.typography.bodySmall)
            }
            if (i < shown.lastIndex) HorizontalDivider()
        }
    }
}

@Composable
private fun Badge(text: String, tint: Color) {
    Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp,
        modifier = Modifier.background(tint, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 2.dp))
}

// --- Info

/**
 * The patient (name, phone, ID), what the screen means, what to do in an emergency, notifications, privacy, and the
 * server with sign-out.
 */
@Composable
internal fun GuardianInfoTab(model: AppModel, onLogOut: () -> Unit) {
    val session = model.serverSession
    val profile = model.guardianProfile ?: GuardianProfile("")
    val name = patientName(model)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val number = GuardianText.emergencyNumber(LocalConfiguration.current.locales[0].country)
    var notificationsOn by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    LaunchedEffect(Unit) {
        while (isActive) {  // the guardian may turn them on in Settings and come back
            notificationsOn = NotificationManagerCompat.from(context).areNotificationsEnabled()
            delay(3_000)
        }
    }

    KCard {
        CardHeader("Your patient", Icons.Filled.Person, Kc.Indigo)
        OutlinedTextField(profile.patientName, { model.saveGuardianProfile(profile.copy(patientName = it)) },
            Modifier.fillMaxWidth(), label = { Text("Their name") }, singleLine = true)
        OutlinedTextField(profile.patientPhone, { v -> model.saveGuardianProfile(profile.copy(patientPhone = v.filter { it.isDigit() || it in "+ -()" })) },
            Modifier.fillMaxWidth(), label = { Text("Their phone number") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
        Labeled("Patient ID", session.patientId ?: "–")
        Text("The name and number stay on this phone. The number is for the Call button.", color = secondaryText,
            style = MaterialTheme.typography.bodySmall)
    }

    KCard {
        CardHeader("What the screen means", Icons.Filled.Visibility, Kc.Indigo)
        Meaning(Icons.Filled.Shield, Kc.Green, "All quiet", "Nothing sustained. Readings arrive about every 10 s while the watch is worn.")
        Meaning(Icons.Filled.Visibility, Kc.Orange, "Watching", "Some tremor-like movement just now. Not an emergency: no notification.")
        Meaning(Icons.Filled.Warning, Kc.Red, "Emergency",
            "About a minute of tremor-like movement. You get a notification with the details and, if shared, the location.")
        Meaning(Icons.Filled.CheckCircle, Kc.Green, "All clear",
            "The emergency is over: $name said it was a false alarm, someone answered, or it stopped for 10 minutes.")
        Meaning(Icons.Filled.TheaterComedy, Kc.Orange, "SIMULATED", "Made by the watch's Simulate page for a demo. Not a real reading.")
    }

    KCard {
        CardHeader("If there is an emergency", Icons.Filled.Warning, Kc.Red)
        Step(1, "Call $name. Tremor can be distressing even when it is not dangerous.")
        Step(2, "If they don't answer and you are worried, call $number or go to them. The map shows where their phone is.")
        Step(3, "Tap \"I checked on them\" and say what it was. Your answer is saved for their doctor.")
        Step(4, "If $name taps \"It's a false alarm\" on their phone, your screen turns green.")
    }

    KCard {
        CardHeader("Notifications", Icons.Filled.Notifications, Kc.Indigo, detail = if (notificationsOn) "On" else "Off")
        if (!notificationsOn) {
            OutlinedButton({
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }, Modifier.fillMaxWidth()) { Text("Turn on in Settings") }
        }
        Text("They arrive while Kineon is open, so keep it open while you watch. Kineon checks every 5 seconds while it is open.",
            color = secondaryText, style = MaterialTheme.typography.bodySmall)
    }

    KCard {
        CardHeader("Privacy", Icons.Filled.Lock, Kc.Indigo)
        Text("You see $name's watch readings, daily totals and emergencies. Their location is shown only while an " +
            "emergency is open, and only if they turned on sharing. You don't see their medical record.")
    }

    KCard {
        CardHeader("Kineon server", Icons.Filled.Dns, Kc.Indigo)
        GuardianServerFields(model)
        Labeled("Signed in as", session.account?.email ?: "–")
        if (session.signedIn) TextButton({ scope.launch { session.signOut() } }) {
            Text("Sign out of the server", color = MaterialTheme.colorScheme.error)
        }
    }

    KCard {
        CardHeader("This phone", Icons.Filled.Person, Kc.Indigo)
        TextButton({ model.switchRole("patient") }) {
            Text(if (model.account != null) "Switch to Patient" else "Sign in as a Patient")
        }
        TextButton(onLogOut) { Text("Log Out", color = MaterialTheme.colorScheme.error) }
    }
    Disclaimer()
}

@Composable
private fun Labeled(title: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(title, Modifier.weight(1f), color = secondaryText)
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Meaning(icon: ImageVector, tint: Color, title: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(text, color = secondaryText, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Step(n: Int, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.size(24.dp).background(Kc.Red, CircleShape), contentAlignment = Alignment.Center) {
            Text("$n", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        Spacer(Modifier.width(12.dp))
        Text(text)
    }
}
