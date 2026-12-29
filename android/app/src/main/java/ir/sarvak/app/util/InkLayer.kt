package ir.sarvak.app.util

/** خط‌ها را به بلوک درست یادداشت می‌سپارد، طوری که متن از جایش تکان نخورد. */
object InkLayer {
    private fun filled(b: RichBlock) = when (b.type) {
        RichBlockType.DRAWING -> !b.isOverlay
        RichBlockType.TABLE -> true
        else -> b.text.isNotBlank()
    }

    /**
     * [span] جای هر بلوک است (بالا و پایین، در کاغذ ۱۰۰۰تایی) و [gap] فاصله‌ای که صفحه بین آن و نقاشیِ بعدش می‌گذارد.
     * زیر همه‌ی نوشته‌ها دست‌نوشته جای خودش را باز می‌کند؛ روی نوشته‌ها فقط روی متن می‌نشیند.
     * دست‌نوشته‌ی روی متن پیش از همان پاراگراف می‌ماند تا با بلند شدن پاراگراف جابه‌جا نشود؛ فقط برای عنوان بعد از آن است.
     */
    fun draw(blocks: List<RichBlock>, stroke: InkStroke, gap: (RichBlock) -> Int = { 0 }, span: (RichBlock) -> IntRange?): List<RichBlock> {
        val y = stroke.y(0)
        val last = blocks.indexOfLast(::filled).coerceAtLeast(0)
        val end = span(blocks[last])?.last ?: 0
        val over = blocks.indices.lastOrNull { i -> (span(blocks[i])?.first ?: Int.MAX_VALUE) <= y } ?: 0
        val below = y >= end || over > last
        val spot: Int // جای دست‌نوشته‌ی تازه، اگر لازم شود
        val top: Int
        val here = when {
            !below && blocks[over].type == RichBlockType.DRAWING -> over
            below && blocks[last].type == RichBlockType.DRAWING -> last
            else -> null
        }
        if (here != null) return add(blocks, here, stroke, span(blocks[here])?.first ?: 0)
        if (below || over == 0) { spot = (if (below) last else 0) + 1; top = (span(blocks[spot - 1])?.last ?: 0) + gap(blocks[spot - 1]) }
        else { spot = over; top = span(blocks[over])?.first ?: 0 }
        val near = if (below || over == 0) spot else spot - 1
        blocks.getOrNull(near)?.takeIf { it.type == RichBlockType.DRAWING }?.let { return add(blocks, near, stroke, span(it)?.first ?: top) }
        val list = blocks.toMutableList()
        list.add(spot, RichBlock(type = RichBlockType.DRAWING, inkHeight = 0))
        if (spot == list.lastIndex) list.add(RichBlock())
        return add(list, spot, stroke, top)
    }

    private fun add(blocks: List<RichBlock>, at: Int, stroke: InkStroke, top: Int): List<RichBlock> {
        val old = blocks[at]
        val strokes = Ink.decode(old.ink) + Ink.moved(stroke, -top)
        val bottom = Ink.bottom(strokes)
        val space = if (old.ink.isEmpty()) 0 else Ink.space(old)
        val grown = if (bottom > 0 && blocks.drop(at + 1).none(::filled)) maxOf(space, bottom + Ink.MARGIN) else space
        return blocks.toMutableList().also { it[at] = old.copy(ink = Ink.encode(strokes), inkHeight = grown) }
    }

    fun erase(blocks: List<RichBlock>, x: Int, y: Int, span: (RichBlock) -> IntRange?): List<RichBlock> {
        var changed = false
        val list = blocks.mapNotNull { b ->
            val top = if (b.type == RichBlockType.DRAWING) span(b)?.first else null
            if (top == null) return@mapNotNull b
            val strokes = Ink.decode(b.ink)
            val left = strokes.filterNot { it.touches(x.toFloat(), (y - top).toFloat(), 20f) }
            if (left.size == strokes.size) return@mapNotNull b
            changed = true
            // جای خالی همان‌قدر می‌ماند تا بقیه‌ی صفحه زیر پاک‌کن بالا نپرد
            if (left.isEmpty()) null else b.copy(ink = Ink.encode(left), inkHeight = Ink.space(b))
        }
        return if (changed) list.ifEmpty { listOf(RichBlock()) } else blocks
    }

    /** خط‌هایی که از بالا به پایین به هم می‌رسند، یک شکل حساب می‌شوند. */
    private class Shape(val strokes: List<InkStroke>) {
        val top = Ink.top(strokes)
        val bottom = Ink.bottom(strokes)
        val middle get() = (top + bottom) / 2
    }

    private fun shapes(strokes: List<InkStroke>): List<Shape> {
        val groups = mutableListOf<MutableList<InkStroke>>()
        var low = Int.MIN_VALUE
        strokes.sortedBy { Ink.top(listOf(it)) }.forEach { s ->
            if (groups.isEmpty() || Ink.top(listOf(s)) > low) groups.add(mutableListOf(s)) else groups.last().add(s)
            low = maxOf(low, Ink.bottom(listOf(s)))
        }
        // ترتیب کشیدن می‌ماند تا روی هم افتادن خط‌ها عوض نشود
        return groups.map { g -> Shape(strokes.filter { it in g }) }
    }

    /** اندازه‌ی واقعی: جای خالی مانده از خط‌های پاک‌شده زیر شکل نمی‌ماند. */
    private fun fitted(b: RichBlock, strokes: List<InkStroke>) =
        b.copy(ink = Ink.encode(strokes), inkHeight = minOf(Ink.space(b), (Ink.bottom(strokes) + Ink.MARGIN).coerceAtLeast(0)))

    /**
     * با بستن قلم، جای نوشتن با جای تازه‌ی شکل‌ها یکی می‌شود: جای خالی پاک‌شده‌ها جمع می‌شود
     * و شکلی که از جای خودش بیرون برده شده به همان‌جایی می‌پیوندد که حالا هست.
     */
    fun settle(blocks: List<RichBlock>, gap: (RichBlock) -> Int = { 0 }, span: (RichBlock) -> IntRange?): List<RichBlock> {
        val moved = mutableListOf<Shape>()
        val list = blocks.mapNotNull { b ->
            val top = if (b.type == RichBlockType.DRAWING && !b.isOverlay) span(b)?.first else null
            if (top == null) return@mapNotNull b
            val space = Ink.space(b)
            val (away, home) = shapes(Ink.decode(b.ink)).partition { it.middle < 0 || it.middle > space }
            away.forEach { s -> moved.add(Shape(s.strokes.map { Ink.moved(it, top) })) }
            val gone = away.flatMap { it.strokes }.toSet()
            if (home.isEmpty()) null else fitted(b, Ink.decode(b.ink).filterNot { it in gone })
        }.ifEmpty { listOf(RichBlock()) }.toMutableList()
        moved.sortedBy { it.top }.forEach { s -> settleShape(list, s, gap, span) }
        if (list.last().type.isObject) list.add(RichBlock())
        return if (list == blocks) blocks else list
    }

    private fun settleShape(list: MutableList<RichBlock>, s: Shape, gap: (RichBlock) -> Int, span: (RichBlock) -> IntRange?) {
        fun first(b: RichBlock) = span(b)?.first ?: 0
        fun put(at: Int, top: Int, room: Boolean) = list.add(at, RichBlock(type = RichBlockType.DRAWING, ink = Ink.encode(s.strokes.map { Ink.moved(it, -top) }), inkHeight = if (room) s.bottom - top + Ink.MARGIN else 0))
        fun join(at: Int, room: Boolean) {
            val b = list[at]
            val all = Ink.decode(b.ink) + s.strokes.map { Ink.moved(it, -first(b)) }
            list[at] = b.copy(ink = Ink.encode(all), inkHeight = if (room) maxOf(Ink.space(b), Ink.bottom(all) + Ink.MARGIN) else Ink.space(b))
        }
        val last = list.indexOfLast(::filled).coerceAtLeast(0)
        val anchor = list[last]
        // شکل‌هایی که همین حالا نشسته‌اند هنوز در صفحه اندازه نشده‌اند
        val known = list.indices.filter { span(list[it]) != null }
        if (anchor.type == RichBlockType.DRAWING && span(anchor) != null && s.top >= first(anchor)) return join(last, true)
        val end = (span(anchor)?.last ?: 0) + gap(anchor)
        if (s.middle >= end) return put(last + 1, end, true)
        val over = known.lastOrNull { first(list[it]) <= s.top } ?: 0
        if (list[over].type == RichBlockType.DRAWING) return join(over, false)
        if (over == 0) put(1, (span(list[0])?.last ?: 0) + gap(list[0]), false) else put(over, first(list[over]), false)
    }

    /**
     * لمس [y] در بلوک نقاشی [id]: اگر آن‌جا خالی است، خط نوشته‌ی همان‌جا؛ اگر روی شکل است null.
     * شکل‌های پایین‌تر سر جایشان می‌مانند؛ [line] بلندی یک خط و [gap] فاصله‌ی خط و نقاشی است.
     */
    fun writeAt(blocks: List<RichBlock>, id: String, y: Int, line: Int, gap: Int): Pair<List<RichBlock>, String>? {
        val at = blocks.indexOfFirst { it.id == id }
        val drawing = blocks.getOrNull(at) ?: return null
        val strokes = Ink.decode(drawing.ink)
        val all = shapes(strokes)
        val over = all.filter { y > it.bottom - Ink.MARGIN / 3 }
        val under = all.filter { it !in over }
        if (under.isNotEmpty() && (y >= under.first().top - Ink.MARGIN / 3 || under.first().top - (over.lastOrNull()?.bottom ?: 0) < line)) return null
        val list = blocks.toMutableList()
        val fresh = RichBlock(type = RichBlockType.BODY, text = "")
        val kept = over.flatMap { it.strokes }.toSet()
        fun keep(top: Boolean) = strokes.filter { (it in kept) == top }
        if (under.isEmpty()) {
            list[at] = fitted(drawing, strokes)
            val next = list.drop(at + 1).firstOrNull { !it.isOverlay }
            if (next != null && !next.type.isObject) return list to next.id
            list.add(at + 1, fresh)
            return list to fresh.id
        }
        if (over.isEmpty()) {
            val before = list.take(at).lastOrNull { !it.isOverlay }
            if (before != null && before.type == RichBlockType.BODY && before.text.isEmpty()) return blocks to before.id
            list.add(at, fresh)
            list[at + 1] = raised(drawing, line + gap)
            return list to fresh.id
        }
        val upper = fitted(drawing, keep(true))
        list[at] = upper
        list.add(at + 1, fresh)
        list.add(at + 2, raised(RichBlock(type = RichBlockType.DRAWING, ink = Ink.encode(keep(false)), inkHeight = Ink.space(drawing)), upper.inkHeight + gap + line + gap))
        return list to fresh.id
    }

    /** خط تازه‌ی بالای نقاشی از جای خالی بالای شکل برمی‌دارد، تا خود شکل در صفحه تکان نخورد. */
    private fun raised(b: RichBlock, by: Int): RichBlock {
        val strokes = Ink.decode(b.ink)
        val step = minOf(by, Ink.top(strokes) - Ink.MARGIN / 3).coerceAtLeast(0)
        return b.copy(ink = Ink.encode(strokes.map { Ink.moved(it, -step) }), inkHeight = Ink.space(b) - step)
    }

    /** یک خط به بالای نقاشی [at] اضافه ([by] مثبت) یا از آن کم شد؛ اگر بالای شکل خالی است، شکل سر جایش می‌ماند. */
    fun hold(blocks: List<RichBlock>, at: Int, by: Int): List<RichBlock> {
        val b = blocks.getOrNull(at)?.takeIf { it.type == RichBlockType.DRAWING && !it.isOverlay } ?: return blocks
        val lead = Ink.top(Ink.decode(b.ink))
        val next = when {
            by > 0 && lead >= by -> raised(b, by)
            by < 0 && lead >= -by -> b.copy(ink = Ink.encode(Ink.decode(b.ink).map { Ink.moved(it, -by) }), inkHeight = Ink.space(b) - by)
            else -> return blocks
        }
        return blocks.toMutableList().also { it[at] = next }
    }

    /** لبه‌ی پایین شکل‌هایی که از زیر آخرین نوشته بیرون زده‌اند؛ اگر نباشد null. */
    fun hanging(blocks: List<RichBlock>, span: (RichBlock) -> IntRange?): Int? =
        blocks.filter { hangs(it, end(blocks, span), span) }.maxOfOrNull { (span(it)?.first ?: 0) + Ink.bottom(Ink.decode(it.ink)) }

    /**
     * زیر شکلی که روی آخرین نوشته کشیده شده جا باز می‌کند تا بشود پایینش نوشت.
     * شکل در صفحه تکان نمی‌خورد؛ فقط از «روی متن» به «بعد از متن» می‌رود.
     */
    fun openBelow(blocks: List<RichBlock>, gap: (RichBlock) -> Int = { 0 }, span: (RichBlock) -> IntRange?): List<RichBlock> {
        val end = end(blocks, span)
        val loose = blocks.filter { hangs(it, end, span) }
        if (loose.isEmpty()) return blocks
        val anchor = blocks[blocks.indexOfLast(::filled).coerceAtLeast(0)]
        val onDrawing = anchor.type == RichBlockType.DRAWING
        val top = if (onDrawing) span(anchor)?.first ?: 0 else end + gap(anchor)
        val strokes = (if (onDrawing) Ink.decode(anchor.ink) else emptyList()) +
            loose.flatMap { b -> Ink.decode(b.ink).map { Ink.moved(it, (span(b)?.first ?: 0) - top) } }
        val room = maxOf(if (onDrawing) Ink.space(anchor) else 0, Ink.bottom(strokes) + Ink.MARGIN)
        val drawing = (if (onDrawing) anchor else loose.first()).copy(ink = Ink.encode(strokes), inkHeight = room)
        val gone = loose.map { it.id }.toSet()
        val list = blocks.filterNot { it.id in gone }.toMutableList()
        val at = list.indexOfFirst { it.id == anchor.id }
        if (onDrawing) list[at] = drawing else list.add(at + 1, drawing)
        if (list.last().type.isObject) list.add(RichBlock())
        return list
    }

    private fun end(blocks: List<RichBlock>, span: (RichBlock) -> IntRange?) = blocks.getOrNull(blocks.indexOfLast(::filled).coerceAtLeast(0))?.let { span(it)?.last } ?: 0
    private fun hangs(b: RichBlock, end: Int, span: (RichBlock) -> IntRange?) = b.isOverlay && (span(b)?.first ?: Int.MIN_VALUE / 2) + Ink.bottom(Ink.decode(b.ink)) > end

    /** شکلی که روی پاراگراف است هنگام Enter کنار همان می‌ماند: خط تازه زیر شکل می‌رود. */
    private fun covers(b: RichBlock?, fresh: Int) = b != null && b.type == RichBlockType.DRAWING && (if (b.isOverlay) fresh == 1 else Ink.top(Ink.decode(b.ink)) < 0)

    fun afterSplit(blocks: List<RichBlock>, fresh: Int): List<RichBlock> =
        if (covers(blocks.getOrNull(fresh + 1), fresh)) blocks.toMutableList().also { it[fresh] = blocks[fresh + 1]; it[fresh + 1] = blocks[fresh] } else blocks

    /** خط‌خطیِ روی متن نباید جلوی Backspace را بگیرد: برای لحظه‌ی چسباندن کنار می‌رود و به خط بالایی می‌رسد. */
    fun beforeMerge(blocks: List<RichBlock>, at: Int): Pair<List<RichBlock>, Int> {
        if (at < 2 || !blocks[at - 1].isOverlay || blocks[at - 2].type.isObject) return blocks to at
        return blocks.toMutableList().also { it[at - 1] = blocks[at]; it[at] = blocks[at - 1] } to at - 1
    }
}
