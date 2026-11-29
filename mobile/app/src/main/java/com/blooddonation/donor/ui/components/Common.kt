package com.blooddonation.donor.ui.components

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blooddonation.donor.R
import com.blooddonation.donor.data.model.BloodGroup
import com.blooddonation.donor.ui.theme.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val FieldShape = RoundedCornerShape(14.dp)

/** One entry of the overflow menu (the three dots) shown in the top bar. */
data class MenuAction(val label: String, val onClick: () -> Unit)

/** The screens that host the top bar provide the menu entries here, so every screen shares the same menu. */
val LocalTopBarMenu = compositionLocalOf<List<MenuAction>> { emptyList() }

/** White top bar with the emblem; used once the donor is logged in. Shows the overflow menu when entries are provided. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrandTopBar() {
    val menu = LocalTopBarMenu.current
    var open by remember { mutableStateOf(false) }
    Column {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.logo_emblem),
                        contentDescription = null,
                        modifier = Modifier.height(34.dp),
                        contentScale = ContentScale.Fit,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.app_name), fontWeight = FontWeight.ExtraBold, color = Crimson)
                }
            },
            actions = {
                if (menu.isNotEmpty()) {
                    Box {
                        IconButton(onClick = { open = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.menu_more), tint = Crimson)
                        }
                        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = Color.White) {
                            menu.forEach { action ->
                                DropdownMenuItem(
                                    text = { Text(action.label) },
                                    onClick = { open = false; action.onClick() },
                                )
                            }
                        }
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
        )
        HorizontalDivider(color = Border)
    }
}

/** Top bar of a detail screen: title and a back arrow. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackTopBar(title: String, onBack: () -> Unit) {
    Column {
        TopAppBar(
            title = { Text(title, fontWeight = FontWeight.ExtraBold, color = Crimson) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = Crimson)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
        )
        HorizontalDivider(color = Border)
    }
}

/** Shared layout of the logged-out screens: gradient background, big logo, scrollable column. */
@Composable
fun AuthScaffold(logoHeight: Dp = 150.dp, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(AuthBackground)) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.logo_full),
                contentDescription = stringResource(R.string.g4_logo_desc),
                modifier = Modifier.height(logoHeight),
                contentScale = ContentScale.Fit,
            )
            content()
            Spacer(Modifier.height(8.dp))
        }
    }
}

enum class BannerKind { Error, Success }

@Composable
fun Banner(text: String, kind: BannerKind = BannerKind.Error) {
    val bg = if (kind == BannerKind.Error) ErrorBg else SuccessBg
    val fg = if (kind == BannerKind.Error) DarkCrimson else SuccessFg
    Surface(
        color = bg,
        shape = FieldShape,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(text, color = fg, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun FormCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, Border),
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
fun SectionTitle(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = FieldShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Crimson,
            disabledContainerColor = Crimson.copy(alpha = 0.45f),
            disabledContentColor = Color.White,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth().heightIn(min = 54.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
            Text(text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
        }
    }
}

/** Outlined button in the brand red (e.g. Log out, Change password). */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        shape = FieldShape,
        border = BorderStroke(1.5.dp, Crimson),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Crimson),
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
    ) {
        Text(text, fontWeight = FontWeight.Bold)
    }
}

/** Small label + value pair for read-only information. */
@Composable
fun InfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Muted)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Crimson,
    focusedLabelColor = Crimson,
    cursorColor = Crimson,
    focusedLeadingIconColor = Crimson,
    unfocusedBorderColor = Border,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
)

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    isPassword: Boolean = false,
    onDone: (() -> Unit)? = null,
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = if (error != null) { { Text(error) } } else null,
        leadingIcon = if (leadingIcon != null) { { Icon(leadingIcon, contentDescription = null) } } else null,
        visualTransformation = if (isPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (isPassword) {
            { TextButton(onClick = { visible = !visible }) { Text(stringResource(if (visible) R.string.g4_hide else R.string.g4_show), color = Crimson) } }
        } else null,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        colors = fieldColors(),
        shape = FieldShape,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun <T> DropdownField(
    label: String,
    valueText: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(
            value = valueText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            isError = error != null,
            supportingText = if (error != null) { { Text(error) } } else null,
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
            colors = fieldColors(),
            shape = FieldShape,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(Modifier.matchParentSize().clickable(onClickLabel = stringResource(R.string.g4_choose, label)) { expanded = true })
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = { onSelect(option); expanded = false },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirthDateField(value: LocalDate?, onChange: (LocalDate) -> Unit, error: String?, modifier: Modifier = Modifier) {
    var showPicker by remember { mutableStateOf(false) }
    val formatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }

    Box(modifier) {
        OutlinedTextField(
            value = value?.format(formatter).orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.g4_birth_label)) },
            placeholder = { Text(stringResource(R.string.g4_date_placeholder)) },
            isError = error != null,
            supportingText = if (error != null) { { Text(error) } } else null,
            trailingIcon = { Icon(Icons.Default.DateRange, contentDescription = null) },
            colors = fieldColors(),
            shape = FieldShape,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(Modifier.matchParentSize().clickable(onClickLabel = stringResource(R.string.g4_choose_birth)) { showPicker = true })
    }

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = value?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
            yearRange = 1930..LocalDate.now().year,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= System.currentTimeMillis()
            },
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showPicker = false
                }) { Text(stringResource(R.string.g4_ok), color = Crimson) }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.g4_cancel), color = Muted) } },
        ) { DatePicker(state = state) }
    }
}

/** 4 x 2 grid of blood groups; the selected one is filled with the brand red. */
@Composable
fun BloodGroupSelector(selected: BloodGroup?, onSelect: (BloodGroup) -> Unit, error: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BloodGroup.entries.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { group ->
                    val isSelected = group == selected
                    Surface(
                        onClick = { onSelect(group) },
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) Crimson else Blush,
                        contentColor = if (isSelected) Color.White else DarkCrimson,
                        border = BorderStroke(1.dp, if (isSelected) Crimson else Border),
                        shadowElevation = if (isSelected) 4.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .semantics { this.selected = isSelected },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(group.label, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}


/** Date picker field for dates up to today (e.g. a donation date). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    value: LocalDate?,
    onChange: (LocalDate) -> Unit,
    error: String?,
    modifier: Modifier = Modifier,
    firstYear: Int = 2000,
) {
    var showPicker by remember { mutableStateOf(false) }
    val formatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }

    Box(modifier) {
        OutlinedTextField(
            value = value?.format(formatter).orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text(stringResource(R.string.g4_date_placeholder)) },
            isError = error != null,
            supportingText = if (error != null) { { Text(error) } } else null,
            trailingIcon = { Icon(Icons.Default.DateRange, contentDescription = null) },
            colors = fieldColors(),
            shape = FieldShape,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(Modifier.matchParentSize().clickable(onClickLabel = stringResource(R.string.g4_choose, label)) { showPicker = true })
    }

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = value?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
            yearRange = firstYear..LocalDate.now().year,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= System.currentTimeMillis()
            },
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showPicker = false
                }) { Text(stringResource(R.string.g4_ok), color = Crimson) }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.g4_cancel), color = Muted) } },
        ) { DatePicker(state = state) }
    }
}
