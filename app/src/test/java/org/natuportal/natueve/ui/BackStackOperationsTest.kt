package org.natuportal.natueve.ui

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class BackStackOperationsTest {
    private val list = "一覧"
    private val detail = "詳細"
    private val otherDetail = "別の詳細"
    private val comingSoon = "Coming Soon"

    @Test
    fun `連続2回の戻るで一覧が残る`() {
        listOf(detail, comingSoon).forEach { top ->
            val backStack = mutableListOf(list, top)

            backStack.goBack()
            backStack.goBack()

            assertEquals(listOf(list), backStack)
        }
    }

    @Test
    fun `画面内のもどるとシステムの戻るが続けて届いても一覧が残る`() {
        val buttonFirst = mutableListOf(list, detail)
        buttonFirst.goBackFrom(detail)
        buttonFirst.goBack()
        assertEquals(listOf(list), buttonFirst)

        val systemFirst = mutableListOf(list, detail)
        systemFirst.goBack()
        systemFirst.goBackFrom(detail)
        assertEquals(listOf(list), systemFirst)
    }

    @Test
    fun `戻るは1枚ずつ閉じる`() {
        val backStack = mutableListOf(list, detail, comingSoon)

        backStack.goBack()
        assertEquals(listOf(list, detail), backStack)

        backStack.goBackFrom(detail)
        assertEquals(listOf(list), backStack)
    }

    @Test
    fun `同じ画面を二重に積まない`() {
        val backStack = mutableListOf(list)

        backStack.openFrom(list, detail)
        backStack.openFrom(list, detail)

        assertEquals(listOf(list, detail), backStack)
    }

    @Test
    fun `上にある画面以外からの操作は無視する`() {
        val backStack = mutableListOf(list, detail, comingSoon)

        backStack.openFrom(list, otherDetail)
        backStack.openFrom(detail, comingSoon)
        backStack.goBackFrom(detail)

        assertEquals(listOf(list, detail, comingSoon), backStack)
    }

    @Test
    fun `一覧だけのときは画面内のもどるでも消えない`() {
        val backStack = mutableListOf(list)

        backStack.goBackFrom(list)

        assertEquals(listOf(list), backStack)
    }
}
