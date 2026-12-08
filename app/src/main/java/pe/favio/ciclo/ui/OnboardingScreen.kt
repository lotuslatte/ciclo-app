package pe.favio.ciclo.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import pe.favio.ciclo.R
import pe.favio.ciclo.data.Settings
import pe.favio.ciclo.domain.Phase
import pe.favio.ciclo.ui.theme.C
import pe.favio.ciclo.ui.theme.Fraunces
import pe.favio.ciclo.ui.theme.ringColor
import java.time.LocalDate

/** What the setup page collected. [lastStart] is null when the user will mark it later. */
data class SetupResult(val settings: Settings, val lastStart: LocalDate?)

private const val PAGES = 5

@Composable
fun OnboardingScreen(
    initial: Settings,
    hasData: Boolean,
    today: LocalDate,
    onFinish: (SetupResult) -> Unit,
) {
    val pager = rememberPagerState { PAGES }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current

    // Saveable: the pager keeps its page across a rotation, so the answers must survive it too
    // (losing "accepted" on a later page would leave the guide stuck with a disabled button).
    var unknownCycle by rememberSaveable { mutableStateOf(false) }
    var cycle by rememberSaveable { mutableStateOf(initial.defaultCycle) }
    var period by rememberSaveable { mutableStateOf(initial.defaultPeriod) }
    var reminders by rememberSaveable { mutableStateOf(initial.remindPeriod) }
    var lastStartKey by rememberSaveable { mutableStateOf<String?>(null) }
    val lastStart = lastStartKey?.let(LocalDate::parse)
    var picking by remember { mutableStateOf(false) }
    // Consent: required once; replaying the guide later starts accepted.
    var accepted by rememberSaveable { mutableStateOf(initial.onboarded) }

    BackHandler(enabled = pager.currentPage > 0) {
        scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun askPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    fun finish() {
        if (reminders) askPermission()
        onFinish(
            SetupResult(
                initial.copy(
                    defaultCycle = if (unknownCycle) 28 else cycle,
                    defaultPeriod = period,
                    remindPeriod = reminders,
                    onboarded = true,
                ),
                lastStart,
            ),
        )
    }

    Column(Modifier.fillMaxSize().background(C.Bg).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.onboarding_page_of, pager.currentPage + 1, PAGES), Modifier.weight(1f).padding(start = 8.dp),
                color = C.Muted, fontSize = 13.sp,
            )
            if (accepted && pager.currentPage < PAGES - 1) {
                TextButton({ scope.launch { pager.animateScrollToPage(PAGES - 1) } }) { Text(stringResource(R.string.onboarding_skip), color = C.Muted) }
            }
        }

        HorizontalPager(pager, Modifier.weight(1f), userScrollEnabled = accepted) { page ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                when (page) {
                    0 -> WelcomePage(accepted) { accepted = it }
                    1 -> MarkPage()
                    2 -> ColorsPage()
                    3 -> LogPage()
                    else -> SetupPage(
                        hasData = hasData,
                        today = today,
                        unknownCycle = unknownCycle, onUnknownCycle = { unknownCycle = it },
                        cycle = cycle, onCycle = { cycle = it },
                        period = period, onPeriod = { period = it },
                        reminders = reminders, onReminders = { reminders = it; if (it) askPermission() },
                        lastStart = lastStart, onLastStart = { lastStartKey = it?.toString() },
                        onPickDate = { picking = true },
                    )
                }
            }
        }

        Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(PAGES) { i ->
                    Box(
                        Modifier
                            .height(8.dp)
                            .width(if (i == pager.currentPage) 22.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (i == pager.currentPage) C.RedText else C.BorderStrong),
                    )
                }
            }
            if (pager.currentPage < PAGES - 1) {
                PrimaryButton(
                    stringResource(R.string.onboarding_next), { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                    enabled = accepted,
                )
            } else {
                PrimaryButton(stringResource(R.string.onboarding_start), ::finish)
            }
        }
    }

    if (picking) PastDatePicker(today, onPick = { lastStartKey = it.toString() }, onDismiss = { picking = false })
}

@Composable
private fun PageTitle(text: String) {
    Text(text, Modifier.semantics { heading() }, fontFamily = Fraunces, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp)
}

@Composable
private fun Body(text: String, color: Color = C.Soft) {
    Text(text, color = color, fontSize = 16.sp, lineHeight = 24.sp)
}

@Composable
private fun MiniRing(modifier: Modifier = Modifier) {
    Canvas(modifier.size(150.dp)) {
        val stroke = 14.dp.toPx()
        val inset = stroke / 2
        val arc = Size(size.width - stroke, size.height - stroke)
        val parts = listOf(Phase.MENSTRUAL to 5, Phase.FOLICULAR to 7, Phase.OVULATORIA to 3, Phase.LUTEA to 13)
        var start = -90f
        parts.forEach { (phase, days) ->
            val sweep = days / 28f * 360f
            drawArc(phase.ringColor(), start + 1f, sweep - 2f, false, Offset(inset, inset), arc, style = Stroke(stroke))
            start += sweep
        }
    }
}

@Composable
private fun ColumnScope.WelcomePage(accepted: Boolean, onAccept: (Boolean) -> Unit) {
    Spacer(Modifier.height(12.dp))
    MiniRing(Modifier.align(Alignment.CenterHorizontally))
    PageTitle(stringResource(R.string.onboarding_welcome_title))
    Body(stringResource(R.string.onboarding_welcome_body))
    CCard(bg = C.OkBg, border = C.OkBg) {
        Text(stringResource(R.string.onboarding_private_title), color = C.OkText, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Text(stringResource(R.string.onboarding_private_body), color = C.OkText, fontSize = 14.sp, lineHeight = 20.sp)
    }
    CCard {
        Kicker(stringResource(R.string.onboarding_before), C.RedText)
        Text(
            stringResource(R.string.onboarding_feedback),
            color = C.Soft, fontSize = 14.sp, lineHeight = 20.sp,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .toggleable(value = accepted, onValueChange = onAccept, role = Role.Checkbox)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(accepted, null, colors = CheckboxDefaults.colors(checkedColor = C.Red, uncheckedColor = C.Muted))
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.onboarding_accept),
                fontSize = 14.sp, lineHeight = 20.sp,
            )
        }
    }
}

@Composable
private fun FakeButton(text: String, primary: Boolean) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (primary) C.Red else C.Surface)
            .border(1.5.dp, if (primary) C.Red else C.BorderStrong, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (primary) Color.White else C.Text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp) }
}

@Composable
private fun Step(n: Int, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.size(26.dp).clip(CircleShape).background(C.RedTint), contentAlignment = Alignment.Center) {
            Text("$n", color = C.RedLight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, color = C.Soft, fontSize = 15.sp, lineHeight = 22.sp)
    }
}

@Composable
private fun MarkPage() {
    PageTitle(stringResource(R.string.onboarding_mark_title))
    Step(1, stringResource(R.string.onboarding_mark_step1))
    FakeButton(stringResource(R.string.period_start_today), primary = true)
    Step(2, stringResource(R.string.onboarding_mark_step2))
    FakeButton(stringResource(R.string.period_end_today), primary = true)
    Step(3, stringResource(R.string.onboarding_mark_step3))
    Body(stringResource(R.string.onboarding_mark_undo), C.Muted)
}

@Composable
private fun LegendLine(label: String, swatch: Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(swatch.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, color = C.Soft, fontSize = 15.sp)
    }
}

@Composable
private fun ColorsPage() {
    PageTitle(stringResource(R.string.onboarding_colors_title))
    Body(stringResource(R.string.onboarding_colors_ring))
    Row(verticalAlignment = Alignment.CenterVertically) {
        MiniRing(Modifier.size(110.dp))
        Spacer(Modifier.width(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                Phase.MENSTRUAL to R.string.phase_menstrual,
                Phase.FOLICULAR to R.string.phase_folicular,
                Phase.OVULATORIA to R.string.phase_ovulatoria,
                Phase.LUTEA to R.string.phase_lutea,
            ).forEach { (ph, name) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(ph.ringColor()))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(name), color = C.Soft, fontSize = 14.sp)
                }
            }
        }
    }
    HorizontalDivider(color = C.Divider)
    Body(stringResource(R.string.onboarding_colors_calendar))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LegendLine(stringResource(R.string.onboarding_legend_logged_period), Modifier.clip(CircleShape).background(C.Red))
        LegendLine(stringResource(R.string.cal_legend_predicted), Modifier.drawBehind {
            drawCircle(C.Red, radius = size.minDimension / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))))
        })
        LegendLine(stringResource(R.string.cal_legend_fertile), Modifier.clip(CircleShape).background(C.Lav).drawBehind {
            drawCircle(C.OvulRing, radius = size.minDimension / 2 - 0.75.dp.toPx(), style = Stroke(1.5.dp.toPx()))
        })
        LegendLine(stringResource(R.string.cal_legend_ovulation), Modifier.clip(CircleShape).background(C.Ovul).drawBehind {
            drawCircle(Color.White, radius = size.minDimension / 2 - 3.dp.toPx(), style = Stroke(1.5.dp.toPx()))
        })
        LegendLine(stringResource(R.string.tab_hoy), Modifier.drawBehind { drawCircle(C.Text, radius = size.minDimension / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx())) })
    }
    Body(stringResource(R.string.onboarding_colors_estimates), C.Muted)
}

@Composable
private fun LogPage() {
    PageTitle(stringResource(R.string.onboarding_log_title))
    Step(1, stringResource(R.string.onboarding_log_step1))
    Step(2, stringResource(R.string.onboarding_log_step2))
    Step(3, stringResource(R.string.onboarding_log_step3))
    CCard(bg = C.WarnBg, border = C.WarnBorder) {
        Text(
            stringResource(R.string.onboarding_not_contraceptive),
            color = C.WarnText, fontSize = 14.sp, lineHeight = 20.sp,
        )
    }
}

@Composable
private fun SetupChoice(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.heightIn(min = 46.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) C.RedTint else C.Surface,
        contentColor = if (selected) C.RedLight else C.Text,
        border = BorderStroke(1.5.dp, if (selected) C.Red else C.BorderStrong),
    ) {
        Box(contentAlignment = Alignment.Center) { Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center) }
    }
}

@Composable
private fun SetupPage(
    hasData: Boolean,
    today: LocalDate,
    unknownCycle: Boolean, onUnknownCycle: (Boolean) -> Unit,
    cycle: Int, onCycle: (Int) -> Unit,
    period: Int, onPeriod: (Int) -> Unit,
    reminders: Boolean, onReminders: (Boolean) -> Unit,
    lastStart: LocalDate?, onLastStart: (LocalDate?) -> Unit,
    onPickDate: () -> Unit,
) {
    PageTitle(stringResource(R.string.onboarding_setup_title))
    Body(stringResource(R.string.onboarding_setup_body))

    Group {
        StepperRow(
            stringResource(R.string.onboarding_cycle_length),
            stringResource(if (unknownCycle) R.string.onboarding_cycle_default else R.string.onboarding_cycle_hint),
            cycle, 21..45, enabled = !unknownCycle, onChange = onCycle,
        )
        Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
            SetupChoice(stringResource(R.string.onboarding_dont_know), unknownCycle, { onUnknownCycle(!unknownCycle) }, Modifier.width(120.dp))
        }
        HorizontalDivider(color = C.Divider)
        StepperRow(stringResource(R.string.onboarding_period_length), stringResource(R.string.onboarding_period_hint), period, 2..10, onChange = onPeriod)
    }

    if (!hasData) {
        Text(stringResource(R.string.onboarding_last_start), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        val pickedOther = lastStart != null && lastStart != today
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SetupChoice(stringResource(R.string.tab_hoy), lastStart == today, { onLastStart(today) }, Modifier.weight(1f))
            SetupChoice(if (pickedOther) Fmt.short(lastStart!!) else stringResource(R.string.onboarding_pick_date), pickedOther, onPickDate, Modifier.weight(1f))
            SetupChoice(stringResource(R.string.onboarding_later), lastStart == null, { onLastStart(null) }, Modifier.weight(1f))
        }
        if (lastStart == null) Text(stringResource(R.string.onboarding_mark_later), color = C.Muted, fontSize = 13.sp)
    }

    Group {
        SwitchRow(stringResource(R.string.onboarding_remind), stringResource(R.string.onboarding_remind_hint), reminders, onReminders)
    }
}
