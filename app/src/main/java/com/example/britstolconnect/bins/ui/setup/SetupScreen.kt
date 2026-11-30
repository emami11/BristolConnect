package com.example.britstolconnect.bins.ui.setup

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.britstolconnect.bins.data.HomeLocation
import com.example.britstolconnect.bins.reminders.hasNotificationPermission
import com.example.britstolconnect.bins.ui.theme.BristolBinsTheme
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** e.g. "7 pm" */
private val reminderTimeFormatter = DateTimeFormatter.ofPattern("h a", Locale.UK)

@Composable
fun SetupRoute(
    onDone: () -> Unit,
    viewModel: SetupViewModel = viewModel(factory = SetupViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Android 13+ shows a system "Allow notifications?" pop-up; this receives the answer.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.onRemindersChanged(true) else viewModel.onNotificationPermissionDenied()
    }

    SetupScreen(
        uiState = uiState,
        onBack = onDone,
        onPostcodeChanged = viewModel::onPostcodeChanged,
        onCheckPostcode = viewModel::checkPostcode,
        onDaySelected = viewModel::onDaySelected,
        onBlackBinAnswered = viewModel::onBlackBinAnswered,
        onGardenWasteChanged = viewModel::onGardenWasteChanged,
        onGreenBinAnswered = viewModel::onGreenBinAnswered,
        onRemindersChanged = { wantsReminders ->
            // Only ask for permission at the moment it's needed – when the user switches reminders on.
            if (wantsReminders && !hasNotificationPermission(context)) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.onRemindersChanged(wantsReminders)
            }
        },
        onReminderTimeSelected = viewModel::onReminderTimeSelected,
        onSendTestReminder = viewModel::sendTestReminder,
        onSave = { viewModel.save(onSaved = onDone) }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
    uiState: SetupUiState,
    onBack: () -> Unit,
    onPostcodeChanged: (String) -> Unit,
    onCheckPostcode: () -> Unit,
    onDaySelected: (DayOfWeek) -> Unit,
    onBlackBinAnswered: (Boolean) -> Unit,
    onGardenWasteChanged: (Boolean) -> Unit,
    onGreenBinAnswered: (Boolean) -> Unit,
    onRemindersChanged: (Boolean) -> Unit,
    onReminderTimeSelected: (LocalTime) -> Unit,
    onSendTestReminder: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Your bin days") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                // On tablets and in landscape, keep the form a comfortable reading width, centred.
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = 640.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            QuestionSection(
                title = "What's your postcode?",
                hint = "We check you're in Bristol City Council's area, and use it for local weather alerts."
            ) {
                PostcodeField(
                    input = uiState.postcodeInput,
                    status = uiState.postcodeStatus,
                    onInputChanged = onPostcodeChanged,
                    onCheck = onCheckPostcode
                )
            }

            QuestionSection(title = "Which day are your bins collected?") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    collectionWeekdays.forEach { day ->
                        FilterChip(
                            selected = uiState.collectionDay == day,
                            onClick = { onDaySelected(day) },
                            label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.UK)) }
                        )
                    }
                }
            }

            QuestionSection(
                title = "Is your black bin being collected this week?",
                hint = "Black bins go every other week. Not sure? Check the council's bin day finder or your street's bins."
            ) {
                YesNoChips(answer = uiState.blackBinThisWeek, onAnswer = onBlackBinAnswered)
            }

            QuestionSection(title = "Do you pay for garden waste collection?") {
                LabelledSwitch(checked = uiState.hasGardenWaste, onCheckedChange = onGardenWasteChanged)
            }

            // Only appears (with a slide animation) when garden waste is switched on.
            AnimatedVisibility(visible = uiState.hasGardenWaste) {
                QuestionSection(title = "Is your green bin being collected this week?") {
                    YesNoChips(answer = uiState.greenBinThisWeek, onAnswer = onGreenBinAnswered)
                }
            }

            ReminderSection(
                enabled = uiState.remindersEnabled,
                time = uiState.reminderTime,
                showPermissionHint = uiState.showNotificationPermissionHint,
                onEnabledChanged = onRemindersChanged,
                onTimeSelected = onReminderTimeSelected,
                onSendTest = onSendTestReminder
            )

            Button(
                onClick = onSave,
                enabled = uiState.canSave,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (uiState.isSaving) "Saving…" else "Save")
            }
        }
    }
}

/** Postcode box + Check button, with the result underneath. */
@Composable
private fun PostcodeField(
    input: String,
    status: PostcodeStatus,
    onInputChanged: (String) -> Unit,
    onCheck: () -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val check = {
        keyboard?.hide()
        onCheck()
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = input,
            onValueChange = onInputChanged,
            label = { Text("Postcode") },
            placeholder = { Text("e.g. BS1 5TR") },
            singleLine = true,
            isError = status is PostcodeStatus.Invalid,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(onSearch = { check() }),
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = check,
            enabled = input.isNotBlank() && status !is PostcodeStatus.Checking,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text("Check")
        }
    }

    // liveRegion: screen readers announce the result as soon as it changes.
    Box(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        PostcodeStatusLine(status)
    }
}

@Composable
private fun PostcodeStatusLine(status: PostcodeStatus) {
    when (status) {
        PostcodeStatus.NotChecked -> Unit

        PostcodeStatus.Checking -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Checking…", style = MaterialTheme.typography.bodyMedium)
        }

        is PostcodeStatus.Valid -> Text(
            text = "✓ ${status.location.postcode}" +
                (status.location.ward?.let { " · $it" } ?: "") +
                " · Bristol City Council",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )

        is PostcodeStatus.Invalid -> Text(
            text = status.message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error
        )
    }
}

/** Reminder on/off, time choice, and a test button. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderSection(
    enabled: Boolean,
    time: LocalTime,
    showPermissionHint: Boolean,
    onEnabledChanged: (Boolean) -> Unit,
    onTimeSelected: (LocalTime) -> Unit,
    onSendTest: () -> Unit
) {
    QuestionSection(
        title = "Remind me the evening before",
        hint = "We'll send a notification so you never miss bin day – with a heads-up if it's going to be hot."
    ) {
        LabelledSwitch(checked = enabled, onCheckedChange = onEnabledChanged, onText = "On", offText = "Off")
        if (showPermissionHint) {
            Text(
                text = "Notifications are blocked for this app. Allow them in your phone's Settings to get reminders.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }

    AnimatedVisibility(visible = enabled) {
        QuestionSection(title = "What time?") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                reminderTimeOptions.forEach { option ->
                    FilterChip(
                        selected = option == time,
                        onClick = { onTimeSelected(option) },
                        label = { Text(option.format(reminderTimeFormatter)) }
                    )
                }
            }
            TextButton(onClick = onSendTest) {
                Text("Send a test reminder now")
            }
        }
    }
}

/** A switch with a Yes/No (or On/Off) label beside it. */
@Composable
private fun LabelledSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onText: String = "Yes",
    offText: String = "No"
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(modifier = Modifier.width(12.dp))
        Text(if (checked) onText else offText)
    }
}

/** A question title, an optional hint, and whatever answer controls go underneath. */
@Composable
private fun QuestionSection(
    title: String,
    hint: String? = null,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        if (hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        content()
    }
}

@Composable
private fun YesNoChips(answer: Boolean?, onAnswer: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = answer == true,
            onClick = { onAnswer(true) },
            label = { Text("Yes, this week") }
        )
        FilterChip(
            selected = answer == false,
            onClick = { onAnswer(false) },
            label = { Text("No, next week") }
        )
    }
}

// ---------- Previews ----------

@Composable
private fun PreviewSetup(uiState: SetupUiState) {
    BristolBinsTheme {
        SetupScreen(
            uiState = uiState,
            onBack = {}, onPostcodeChanged = {}, onCheckPostcode = {},
            onDaySelected = {}, onBlackBinAnswered = {},
            onGardenWasteChanged = {}, onGreenBinAnswered = {},
            onRemindersChanged = {}, onReminderTimeSelected = {}, onSendTestReminder = {},
            onSave = {}
        )
    }
}

@Preview(showBackground = true, name = "Empty form")
@Composable
private fun EmptySetupPreview() = PreviewSetup(SetupUiState())

@Preview(showBackground = true, name = "Postcode outside Bristol")
@Composable
private fun WrongCouncilPreview() = PreviewSetup(
    SetupUiState(
        postcodeInput = "BS16 1QY",
        postcodeStatus = PostcodeStatus.Invalid(
            "That postcode is in South Gloucestershire. This app covers Bristol City Council only."
        )
    )
)

@Preview(showBackground = true, name = "All filled in, reminders on", heightDp = 1100)
@Composable
private fun FilledSetupPreview() = PreviewSetup(
    SetupUiState(
        postcodeInput = "BS1 5TR",
        postcodeStatus = PostcodeStatus.Valid(HomeLocation("BS1 5TR", "Hotwells and Harbourside", 51.452605, -2.60207)),
        collectionDay = DayOfWeek.THURSDAY,
        blackBinThisWeek = false,
        hasGardenWaste = true,
        greenBinThisWeek = true,
        remindersEnabled = true
    )
)
