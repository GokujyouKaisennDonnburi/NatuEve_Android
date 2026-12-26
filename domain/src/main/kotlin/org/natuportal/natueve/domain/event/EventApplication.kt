package org.natuportal.natueve.domain.event

/**
 * 定員と申込中の人数。
 *
 * @property total 定員（1 以上）。
 * @property current 申込中の人数。
 */
data class EventCapacity(val total: Int, val current: Int) {
    val remaining: Int get() = (total - current).coerceAtLeast(0)

    val isFull: Boolean get() = remaining == 0

    /**
     * 残りわずかか。残りが「定員の 20% 以下、かつ 10 人以下」のとき（Web と同じ）。
     * 小さいイベントで募集を始めてすぐに出たり、大きいイベントで何十人も残っているのに出たりしないようにするため。
     */
    val isFewLeft: Boolean
        get() = !isFull && remaining <= minOf(total * FEW_LEFT_RATIO, FEW_LEFT_MAX)

    /** 埋まっている割合（0〜1）。 */
    val filledRatio: Float get() = (current.toFloat() / total).coerceIn(0f, 1f)

    companion object {
        private const val FEW_LEFT_RATIO = 0.2
        private const val FEW_LEFT_MAX = 10.0

        /** API の値から作る。定員が未設定か 0 以下なら、定員なしとして null を返す。 */
        fun of(total: Int?, current: Int): EventCapacity? =
            total?.takeIf { it > 0 }?.let { EventCapacity(total = it, current = current) }
    }
}

/** 申し込みボタンの状態。 */
enum class ApplyButtonState {
    /** 「参加を申し込む」 */
    APPLY,

    /** 「外部サイトから申し込む」 */
    APPLY_EXTERNAL,

    /** 満員。押せない。 */
    FULL,

    /** 受付終了。押せない。 */
    CLOSED,
    ;

    val isEnabled: Boolean get() = this == APPLY || this == APPLY_EXTERNAL
}

/**
 * 申し込みボタンの状態を決める（Web の EventParticipationButton と同じ）。
 * 受付終了を最優先にする。外部サイトで申し込むイベントは定員も外部で管理するので、満員にしない。
 */
fun resolveApplyButtonState(event: EventDetail, status: EventDisplayStatus): ApplyButtonState = when {
    status.isReceptionClosed -> ApplyButtonState.CLOSED
    event.externalUrl != null -> ApplyButtonState.APPLY_EXTERNAL
    event.capacity?.isFull == true -> ApplyButtonState.FULL
    else -> ApplyButtonState.APPLY
}
