package ir.sarvak.app.ui.components

import ir.sarvak.app.ui.theme.TypeSize
import ir.sarvak.app.ui.theme.TypeLine
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.DisposableEffect
import ir.sarvak.app.util.ActionSubtaskCodec
import ir.sarvak.app.data.model.ActionSubtask
import ir.sarvak.app.data.model.ActionRepeat
import ir.sarvak.app.data.model.ActionPriority
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.border
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.sarvak.app.data.model.ContactEntity
import ir.sarvak.app.data.model.EntryEntity
import ir.sarvak.app.data.model.OverviewEntryItem
import ir.sarvak.app.ui.theme.LocalSarvakColors
import ir.sarvak.app.util.ActionLane
import ir.sarvak.app.util.ActionLanes
import ir.sarvak.app.util.FollowUps
import ir.sarvak.app.util.Outcomes
import ir.sarvak.app.util.hidden
import ir.sarvak.app.util.PersianDate

private fun iconOf(lane: ActionLane) = when (lane) {
    ActionLane.QUICK -> Icons.Rounded.Bolt
    ActionLane.MINE -> Icons.Rounded.Person
    ActionLane.GIVEN -> Icons.Rounded.Group
}

private fun tintOf(lane: ActionLane) = when (lane) {
    ActionLane.QUICK -> Color(0xFFFF9500)
    ActionLane.MINE -> Color(0xFF007AFF)
    ActionLane.GIVEN -> Color(0xFFAF52DE)
}

private val SECTION_CORNER = 26.dp

/**
 * سه دسته‌ی اقدامات زیر هم، مثل Reminders اپل. هر کار یک ردیف تمام‌عرض است تا متنش بریده نشود.
 * کشیدن به راست «انجام شد» و به چپ «دسته» است؛ نگه داشتن، ثبت نتیجه.
 */
fun LazyListScope.actionSections(
    lanes: Map<ActionLane, List<OverviewEntryItem>>,
    now: Long,
    closed: List<String>,
    swipeGroup: SwipeGroup,
    title: (EntryEntity) -> String,
    onToggle: (ActionLane) -> Unit,
    onOpen: (OverviewEntryItem) -> Unit,
    onOutcome: (OverviewEntryItem) -> Unit,
    onDone: (OverviewEntryItem) -> Unit,
    onMove: (OverviewEntryItem) -> Unit,
    onAdd: (ActionLane) -> Unit
) {
    lanes.forEach { (lane, items) ->
        val open = lane.name !in closed
        item(key = "lane_${lane.name}") { LaneHeader(lane, items.size, open, Modifier.animateItem()) { onToggle(lane) } }
        if (open) {
            items(items.size, key = { "a_${items[it].entry.uuid}" }, contentType = { "action" }) { i ->
                ActionRow(items[i], now, i == 0, swipeGroup, title(items[i].entry), Modifier.animateItem(), onOpen, onOutcome, onDone, onMove)
            }
            item(key = "add_${lane.name}") { AddRow(lane, items.isEmpty(), Modifier.animateItem()) { onAdd(lane) } }
        }
        item(key = "gap_${lane.name}") { Spacer(Modifier.height(10.dp).animateItem()) }
    }
}

@Composable
private fun LaneHeader(lane: ActionLane, count: Int, open: Boolean, modifier: Modifier, onToggle: () -> Unit) {
    val extra = LocalSarvakColors.current
    val turn by animateFloatAsState(if (open) 0f else 90f, spring(dampingRatio = 1f, stiffness = 500f), label = "laneChevron")
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onToggle)
                .semantics { contentDescription = "دسته‌ی ${lane.label}" }.padding(horizontal = 6.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(tintOf(lane)), contentAlignment = Alignment.Center) {
                Icon(iconOf(lane), contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Text(lane.label, fontSize = TypeSize.heading2, lineHeight = TypeLine.heading2, fontWeight = FontWeight.Bold, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
            Text(if (count > 0) PersianDate.toPersianDigits(count.toString()) else "", fontSize = TypeSize.body, lineHeight = TypeLine.body, maxLines = 1, color = extra.mutedText, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = extra.mutedText, modifier = Modifier.size(22.dp).rotate(turn))
        }
    }
}

@Composable
private fun ActionRow(
    item: OverviewEntryItem, now: Long, first: Boolean, swipeGroup: SwipeGroup, title: String, modifier: Modifier,
    onOpen: (OverviewEntryItem) -> Unit, onOutcome: (OverviewEntryItem) -> Unit, onDone: (OverviewEntryItem) -> Unit, onMove: (OverviewEntryItem) -> Unit
) {
    val extra = LocalSarvakColors.current
    val e = item.entry
    val current by rememberUpdatedState(item)
    val due = FollowUps.dueOf(e)
    val late = due != null && due < now
    SwipeRow(
        key = e.uuid, group = swipeGroup,
        modifier = modifier.fillMaxWidth().landing(e.uuid),
        shape = if (first) RoundedCornerShape(topStart = SECTION_CORNER, topEnd = SECTION_CORNER) else RoundedCornerShape(0.dp),
        cardColor = extra.cardBg,
        leading = SwipeAction("انجام شد", Icons.Rounded.Check, extra.feedback) { onDone(current) },
        trailing = SwipeAction("دسته", Icons.Rounded.SwapVert, Color(0xFF8E8E93)) { onMove(current) }
    ) {
        // متن فارسی از راست شروع می‌شود و دایره سمت راستش است
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                Modifier.fillMaxWidth().iosPressClickable(pressColor = rowPressColor(), onLongClick = { onOutcome(current) }) { onOpen(current) }
                    .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)
            ) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).clickable { onOutcome(current) }.semantics { contentDescription = "ثبت نتیجه" },
                    contentAlignment = Alignment.Center
                ) {
                    if (Landing.ticked == e.uuid) TickCircleOnce(24.dp) else TickCircle(false, 24.dp, closed = Outcomes.isUnfinished(e))
                }
                Column(Modifier.weight(1f).padding(start = 8.dp, top = 7.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(title, fontSize = TypeSize.body, lineHeight = TypeLine.body, maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Start, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth())
                    val sofar = Outcomes.label(e)
                    if (sofar.isNotEmpty() && !e.hidden) Text(sofar, fontSize = TypeSize.footnote, lineHeight = TypeLine.footnote, maxLines = 1, textAlign = TextAlign.Start, color = extra.noteText)
                    if (due != null || item.contactName.isNotBlank()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (due != null) Text(
                            "${PersianDate.formatShortDate(due)} · ${PersianDate.formatTime(due)}", fontSize = TypeSize.footnote, lineHeight = TypeLine.footnote, maxLines = 1,
                            fontWeight = if (late) FontWeight.SemiBold else FontWeight.Normal, color = if (late) extra.red else extra.mutedText
                        )
                        if (item.contactName.isNotBlank()) Text(item.contactName, fontSize = TypeSize.footnote, lineHeight = TypeLine.footnote, maxLines = 1, overflow = TextOverflow.Ellipsis, color = extra.mutedText)
                    }
                }
            }
        }
        HorizontalDivider(thickness = 0.75.dp, color = extra.hairline, modifier = Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 56.dp))
    }
}

@Composable
private fun AddRow(lane: ActionLane, alone: Boolean, modifier: Modifier, onAdd: () -> Unit) {
    val extra = LocalSarvakColors.current
    val top = if (alone) SECTION_CORNER else 0.dp
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier.fillMaxWidth()
                .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = SECTION_CORNER, bottomEnd = SECTION_CORNER))
                .iosPressClickable(baseColor = extra.cardBg, pressColor = rowPressColor(), onClick = onAdd)
                .semantics { contentDescription = "اقدام در ${lane.label}" }.padding(start = 8.dp, end = 16.dp).height(52.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, contentDescription = null, tint = extra.noteText, modifier = Modifier.size(24.dp)) }
            Text("اقدام تازه", fontSize = TypeSize.callout, lineHeight = TypeLine.callout, fontWeight = FontWeight.Medium, color = extra.noteText, maxLines = 1)
        }
    }
}

data class ActionForm(val item: OverviewEntryItem?, val lane: ActionLane, val text: String = "")
data class ActionPlan(
    val text: String, val lane: ActionLane, val contact: ContactEntity?, val due: Long?,
    val priority: Int = 0, val repeat: String = "", val steps: List<ActionSubtask> = emptyList(), val sms: Boolean = false
)

fun priorityColor(level: Int): Color = when (level) {
    3 -> Color(0xFFFF3B30)
    2 -> Color(0xFFFF9500)
    else -> Color(0xFF007AFF)
}

private enum class ActionStep { MAIN, DUE, PERSON, LANE, MORE, PRIORITY, REPEAT, STEPS }

/**
 * یک جمله و یک تیک؛ بقیه پشت نمادهای کوچک‌اند.
 * [ActionPlan] فقط وقتی داده می‌شود که چیزی عوض شده باشد. با لمس بیرون هم نوشته ثبت می‌شود تا گم نشود.
 * [owner] یعنی از صفحه‌ی خود فرد باز شده و مخاطب عوض نمی‌شود.
 */
@Composable
fun ActionCard(
    form: ActionForm,
    people: List<ContactEntity>,
    owner: ContactEntity? = null,
    onClose: (ActionPlan?) -> Unit,
    onOpenPerson: ((ActionPlan?) -> Unit)? = null,
    onDone: ((ActionPlan?) -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val extra = LocalSarvakColors.current
    val keyboard = LocalSoftwareKeyboardController.current
    val entry = form.item?.entry
    val now = remember { System.currentTimeMillis() }
    val start = remember {
        ActionPlan(
            entry?.content ?: form.text, form.lane, owner ?: people.firstOrNull { it.uuid == entry?.contactUuid }, entry?.let { FollowUps.dueOf(it) },
            entry?.priority ?: 0, entry?.repeatRule.orEmpty(), ActionSubtaskCodec.decode(entry?.subtasksJson)
        )
    }
    var plan by remember { mutableStateOf(start) }
    var step by remember { mutableStateOf(ActionStep.MAIN) }
    var fresh by remember { mutableStateOf(entry == null) }
    fun result(): ActionPlan? = plan.copy(text = plan.text.trim()).takeIf { it.text.isNotEmpty() && (entry == null || it != start) }
    fun go(next: ActionStep) { keyboard?.hide(); fresh = false; step = next }
    fun set(next: ActionPlan) { plan = next; step = ActionStep.MAIN }

    GlassCard(onLeave = {
        when (step) {
            ActionStep.MAIN -> onClose(result()?.copy(sms = false))
            ActionStep.PRIORITY, ActionStep.REPEAT, ActionStep.STEPS -> step = ActionStep.MORE
            else -> step = ActionStep.MAIN
        }
    }) {
        when (step) {
            ActionStep.MAIN -> {
                CardHeader(iconOf(plan.lane), ActionLanes.title(plan.lane, plan.contact?.name), "دسته") { go(ActionStep.LANE) }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (onDone != null) Box(Modifier.size(40.dp).clip(CircleShape).clickable { onDone(result()) }.semantics { contentDescription = "ثبت نتیجه" }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(25.dp).border(1.5.dp, Color(0xFFB4B4BA), CircleShape))
                    }
                    CardField(plan.text, "چه کاری؟", "متن اقدام", Modifier.weight(1f), big = true, maxLines = 5, autofocus = fresh, onDone = { onClose(result()) }) { plan = plan.copy(text = it) }
                }
                CardTools(enabled = plan.text.isNotBlank(), onDone = { onClose(result()) }) {
                    CardTool(Icons.Outlined.CalendarMonth, "موعد", plan.due?.let { shortDay(it, now) }) { go(ActionStep.DUE) }
                    if (owner == null) CardTool(NotesGlyphs.People, "مخاطب", plan.contact?.name) { go(ActionStep.PERSON) }
                    CardTool(Icons.Rounded.MoreHoriz, "بیشتر", on = plan.priority > 0 || plan.repeat.isNotEmpty() || plan.steps.isNotEmpty() || plan.sms) { go(ActionStep.MORE) }
                }
            }
            ActionStep.DUE -> DueStep(plan.due, "کی یادآوری شود؟") { set(plan.copy(due = it)) }
            ActionStep.PERSON -> PersonStep(people, plan.contact, if (plan.lane == ActionLane.GIVEN) "به چه کسی سپرده‌اید؟" else "با چه کسی؟") { set(plan.copy(contact = it)) }
            ActionStep.LANE -> {
                CardQuestion("در کدام دسته؟")
                CardPills(ActionLane.entries.map { it.label }, plan.lane.ordinal) { set(plan.copy(lane = ActionLane.entries[it])) }
            }
            ActionStep.PRIORITY -> {
                CardQuestion("اولویت")
                CardPills(ActionPriority.entries.map { it.label }, ActionPriority.fromLevel(plan.priority).ordinal) { set(plan.copy(priority = ActionPriority.entries[it].level)) }
            }
            ActionStep.REPEAT -> {
                CardQuestion("تکرار")
                CardPills(ActionRepeat.entries.map { it.label }, ActionRepeat.fromKey(plan.repeat).ordinal) { set(plan.copy(repeat = ActionRepeat.entries[it].key)) }
            }
            ActionStep.STEPS -> StepsStep(plan.steps, { plan = plan.copy(steps = it) }) { step = ActionStep.MAIN }
            ActionStep.MORE -> Column {
                CardLink("مرحله‌ها", plan.steps.size.takeIf { it > 0 }?.let { PersianDate.toPersianDigits(it.toString()) }) { step = ActionStep.STEPS }
                CardLink("اولویت", ActionPriority.fromLevel(plan.priority).label.takeIf { plan.priority > 0 }) { step = ActionStep.PRIORITY }
                CardLink("تکرار", ActionRepeat.fromKey(plan.repeat).label.takeIf { plan.repeat.isNotEmpty() }) { step = ActionStep.REPEAT }
                if (entry == null && !plan.contact?.phone.isNullOrBlank()) CardLink("فرستادن با پیامک", if (plan.sms) "روشن" else null) { set(plan.copy(sms = !plan.sms)) }
                if (onOpenPerson != null) CardLink("صفحه‌ی ${form.item?.contactName}") { onOpenPerson(result()) }
                if (onDelete != null) CardLink("حذف", color = extra.red, onClick = onDelete)
            }
        }
    }
}

@Composable
private fun StepsStep(steps: List<ActionSubtask>, onChange: (List<ActionSubtask>) -> Unit, onDone: () -> Unit) {
    val extra = LocalSarvakColors.current
    var draft by remember { mutableStateOf("") }
    val latest by rememberUpdatedState(steps)
    fun add() { val t = draft.trim(); if (t.isNotEmpty()) { draft = ""; onChange(latest + ActionSubtask(text = t)) } }
    DisposableEffect(Unit) { onDispose { add() } }
    CardQuestion("مرحله‌ها")
    if (steps.isNotEmpty()) Column {
        steps.forEach { s ->
            Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).clickable { onChange(steps.map { if (it.id == s.id) it.copy(done = !it.done) else it }) }.semantics { contentDescription = "انجام ${s.text}" }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(21.dp).clip(CircleShape).background(if (s.done) extra.note else Color.Transparent).border(1.5.dp, if (s.done) extra.note else Color(0xFFB4B4BA), CircleShape))
                }
                Text(s.text, fontSize = TypeSize.callout, lineHeight = TypeLine.callout, color = if (s.done) extra.mutedText else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                Box(Modifier.size(40.dp).clip(CircleShape).clickable { onChange(steps.filterNot { it.id == s.id }) }.semantics { contentDescription = "برداشتن ${s.text}" }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = extra.mutedText, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
    CardField(draft, "مرحله‌ی بعدی…", "مرحله‌ی تازه", autofocus = true, onDone = { add() }) { draft = it }
    CardTools(enabled = true, onDone = { add(); onDone() }) { }
}

@Composable
fun PersonStep(people: List<ContactEntity>, chosen: ContactEntity?, question: String, onPick: (ContactEntity?) -> Unit) {
    val extra = LocalSarvakColors.current
    var query by remember { mutableStateOf("") }
    CardField(query, question, "جست‌وجوی مخاطب", autofocus = true) { query = it }
    val found = people.filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }.take(4)
    Column {
        found.forEach { p ->
            Row(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp)).clickable { onPick(p) }.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                ContactAvatar(name = p.name, colorIndex = p.avatarColor, size = 30.dp, photoUri = p.avatarUri)
                Text(p.name, fontSize = TypeSize.callout, lineHeight = TypeLine.callout, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 12.dp))
            }
        }
        if (found.isEmpty()) CardQuestion("کسی با این نام نیست.")
        if (chosen != null) CardLink("بدون مخاطب", color = extra.mutedText) { onPick(null) }
    }
}

