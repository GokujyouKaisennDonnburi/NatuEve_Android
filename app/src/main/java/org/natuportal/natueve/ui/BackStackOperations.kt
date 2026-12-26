package org.natuportal.natueve.ui

// バックスタックを積む・戻る判定。画面の切り替えが描かれる前に、連打や同時の操作が続けて届いても崩れないようにする。
// Navigation 3 に依存しないリストの操作にして、単体テストで確かめる

/** 画面 [from] が一番上にあるときだけ [key] を開く。連打や、2 枚のカードの同時押しで二重に積まない。 */
internal fun <T> MutableList<T>.openFrom(from: T, key: T) {
    if (lastOrNull() == from) add(key)
}

/** システムの「戻る」。最後の 1 枚は消さない（空のバックスタックを渡すと NavDisplay が落ちる）。 */
internal fun <T> MutableList<T>.goBack() {
    if (size > 1) removeAt(lastIndex)
}

/** 画面 [from] の中の「もどる」。[from] が一番上にあるときだけ戻る。 */
internal fun <T> MutableList<T>.goBackFrom(from: T) {
    if (lastOrNull() == from) goBack()
}
