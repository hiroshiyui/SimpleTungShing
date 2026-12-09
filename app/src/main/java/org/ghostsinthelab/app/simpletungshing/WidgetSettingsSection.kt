package org.ghostsinthelab.app.simpletungshing

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.heading
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.ghostsinthelab.app.simpletungshing.data.MoonMethod
import org.ghostsinthelab.app.simpletungshing.widget.BackgroundStyle
import org.ghostsinthelab.app.simpletungshing.widget.ContentAlignment
import org.ghostsinthelab.app.simpletungshing.widget.TungShingWidgetReceiver
import org.ghostsinthelab.app.simpletungshing.widget.WidgetSettings
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * The widget tab's card: a live [WidgetPreview] of [date] plus controls for every
 * [WidgetSettings] field. Each control reports a whole new settings value through [onChange], which the
 * caller persists (and thereby redraws all widgets).
 */
@Composable
fun WidgetSettingsSection(settings: WidgetSettings, date: LocalDate, onChange: (WidgetSettings) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.settings_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            WidgetPreview(settings, date)
            Note(stringResource(R.string.preview_date_note))
            AddWidgetButton()

            Label(stringResource(R.string.settings_background))
            Choices(
                options = listOf(
                    BackgroundStyle.SOLID to stringResource(R.string.style_solid),
                    BackgroundStyle.GRADIENT to stringResource(R.string.style_gradient),
                    BackgroundStyle.GLASS to stringResource(R.string.style_glass),
                ),
                selected = settings.style,
                onSelect = { onChange(settings.copy(style = it)) },
            )
            // Opacity belongs to the glass style only; the solid and gradient backgrounds are
            // always opaque, so the slider is hidden for them rather than shown with no effect.
            if (settings.style == BackgroundStyle.GLASS) {
                Note(stringResource(R.string.style_glass_note))
                SettingSlider(
                    value = settings.opacity,
                    range = WidgetSettings.OPACITY_RANGE,
                    steps = 15,
                    label = { stringResource(R.string.settings_opacity, (it * 100).roundToInt()) },
                    onCommit = { onChange(settings.copy(opacity = it)) },
                )
            }

            Label(stringResource(R.string.settings_layout))
            DpSlider(
                value = settings.marginDp,
                range = WidgetSettings.MARGIN_RANGE,
                label = { stringResource(R.string.settings_margin, it) },
                onCommit = { onChange(settings.copy(marginDp = it)) },
            )
            DpSlider(
                value = settings.paddingDp,
                range = WidgetSettings.PADDING_RANGE,
                label = { stringResource(R.string.settings_padding, it) },
                onCommit = { onChange(settings.copy(paddingDp = it)) },
            )
            Note(stringResource(R.string.settings_alignment))
            Choices(
                options = listOf(
                    ContentAlignment.START to stringResource(R.string.align_start),
                    ContentAlignment.CENTER to stringResource(R.string.align_center),
                    ContentAlignment.END to stringResource(R.string.align_end),
                ),
                selected = settings.alignment,
                onSelect = { onChange(settings.copy(alignment = it)) },
            )

            // The whole row is the switch, so TalkBack names it by its label.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = settings.showMoon,
                        role = Role.Switch,
                        onValueChange = { onChange(settings.copy(showMoon = it)) },
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Label(stringResource(R.string.settings_show_moon))
                Switch(checked = settings.showMoon, onCheckedChange = null)
            }

            Label(stringResource(R.string.settings_moon_method))
            Choices(
                options = listOf(
                    MoonMethod.LUNAR_DAY to stringResource(R.string.moon_method_lunar),
                    MoonMethod.ASTRONOMICAL to stringResource(R.string.moon_method_astronomical),
                ),
                selected = settings.moonMethod,
                onSelect = { onChange(settings.copy(moonMethod = it)) },
            )
            Note(
                stringResource(
                    when (settings.moonMethod) {
                        MoonMethod.LUNAR_DAY -> R.string.moon_method_lunar_note
                        MoonMethod.ASTRONOMICAL -> R.string.moon_method_astronomical_note
                    },
                ),
            )
        }
    }
}

/** Asks the launcher to pin the widget; hidden when the launcher does not support pinning. */
@Composable
private fun AddWidgetButton() {
    val context = LocalContext.current
    val manager = remember(context) {
        try {
            context.getSystemService(AppWidgetManager::class.java)
        } catch (_: Throwable) {
            null
        }
    }
    if (manager?.isRequestPinAppWidgetSupported != true) return
    val interactionSource = remember { MutableInteractionSource() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    // This section enters composition each time the Widget tab is opened: ripple once
    // from the center to draw the eye to the button.
    LaunchedEffect(Unit) {
        val measured = snapshotFlow { size }.first { it != IntSize.Zero }
        delay(300)
        val press = PressInteraction.Press(Offset(measured.width / 2f, measured.height / 2f))
        interactionSource.emit(press)
        delay(600)
        interactionSource.emit(PressInteraction.Release(press))
    }
    FilledTonalButton(
        onClick = {
            manager.requestPinAppWidget(ComponentName(context, TungShingWidgetReceiver::class.java), null, null)
        },
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { size = it },
        interactionSource = interactionSource,
    ) { Text(stringResource(R.string.add_widget)) }
}

/** A slider that follows the thumb locally while dragging and saves once released. */
@Composable
private fun SettingSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    label: @Composable (Float) -> String,
    onCommit: (Float) -> Unit,
) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shown = dragging ?: value
    val text = label(shown)
    Column {
        Note(text)
        Slider(
            value = shown,
            // The visible label is a separate node, so name the slider with it too.
            modifier = Modifier.semantics { contentDescription = text },
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let(onCommit)
                dragging = null
            },
            valueRange = range,
            steps = steps,
        )
    }
}

/** Whole dp in steps of 2. */
@Composable
private fun DpSlider(value: Int, range: IntRange, label: @Composable (Int) -> String, onCommit: (Int) -> Unit) {
    SettingSlider(
        value = value.toFloat(),
        range = range.first.toFloat()..range.last.toFloat(),
        steps = (range.last - range.first) / 2 - 1,
        label = { label(it.roundToInt()) },
        onCommit = { onCommit(it.roundToInt()) },
    )
}

@Composable
private fun <T> Choices(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    // Intrinsic height lets every segment match the tallest, when a label wraps at a large font size.
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        options.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                modifier = Modifier.fillMaxHeight(),
                selected = value == selected,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
            ) { Text(label) }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
