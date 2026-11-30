package com.hacybeyker.cartera.legacy.account

import com.hacybeyker.cartera.legacy.account.domain.Account
import com.hacybeyker.cartera.legacy.account.domain.LoadPayableAccountsUseCase
import com.hacybeyker.cartera.legacy.core.domain.LegacyError
import com.hacybeyker.cartera.legacy.core.mvp.LoadPhase
import com.hacybeyker.cartera.legacy.flow.domain.PaymentFlow
import com.hacybeyker.cartera.legacy.testing.FakeAccountRepository
import com.hacybeyker.cartera.legacy.testing.FakeLegacyFeatureFlags
import com.hacybeyker.cartera.legacy.testing.RecordingAccountView
import com.hacybeyker.cartera.legacy.testing.Samples
import com.hacybeyker.cartera.legacy.testing.TestSchedulerProvider
import com.hacybeyker.cartera.legacy.testing.failure
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.subjects.SingleSubject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountPresenterTest {
    private val schedulers = TestSchedulerProvider()
    private val repository = FakeAccountRepository().apply {
        respond = { Single.just(listOf(Samples.sueldo, Samples.gastos, Samples.dolares)) }
    }
    private val flow = PaymentFlow().apply {
        chooseBiller(Samples.luz)
        chooseCustomerCode("100200")
        chooseDebts("Ana Torres", Samples.luzDebts.debts)
    }
    private val flags = FakeLegacyFeatureFlags()
    private val presenter = AccountPresenter(LoadPayableAccountsUseCase(repository), flow, flags, schedulers)
    private val view = RecordingAccountView()

    private fun settle() = schedulers.scheduler.triggerActions()

    private fun loaded() {
        presenter.attach(view)
        settle()
    }

    /** Lo que hace el Fragment al entrar a la pantalla: engancha la vista y, enseguida, queda a la vista. */
    private fun enter() {
        presenter.attach(view)
        presenter.onResumed()
        settle()
    }

    /** La app vuelve a primer plano: la vista sigue enganchada y solo se reanuda. */
    private fun returnToForeground() {
        presenter.onResumed()
        settle()
    }

    /** Cada petición queda en vuelo hasta que el test la responde. */
    private fun pendingAnswers(): List<SingleSubject<List<Account>>> {
        val answers = mutableListOf<SingleSubject<List<Account>>>()
        repository.respond = { SingleSubject.create<List<Account>>().also { answers += it } }
        return answers
    }

    @Test
    fun `the summary of the debts and the total show while the accounts load`() {
        presenter.attach(view)

        assertEquals(LoadPhase.LOADING, view.last.phase)
        assertEquals("Luz del Norte", view.last.billerName)
        assertEquals(
            listOf(SummaryLine("Octubre 2026", "S/ 85.40"), SummaryLine("Noviembre 2026", "S/ 92.10")),
            view.last.summary
        )
        assertEquals("S/ 177.50", view.last.totalLabel)
    }

    @Test
    fun `only the accounts in soles are offered and none is chosen`() {
        loaded()

        assertEquals(LoadPhase.CONTENT, view.last.phase)
        assertEquals(
            listOf(
                AccountOption("ACC-001", "Cuenta Sueldo", "****4821", "S/ 8,450.75"),
                AccountOption("ACC-002", "Cuenta Gastos", "****9034", "S/ 2,300.00")
            ),
            view.last.options
        )
        assertNull(view.last.selectedId)
        assertFalse(view.last.canContinue)
    }

    @Test
    fun `with the balances hidden the options carry no balance and the rest of the screen is the same`() {
        flow.start(balancesVisible = false)

        loaded()

        assertEquals(LoadPhase.CONTENT, view.last.phase)
        assertEquals(
            listOf(
                AccountOption("ACC-001", "Cuenta Sueldo", "****4821", null),
                AccountOption("ACC-002", "Cuenta Gastos", "****9034", null)
            ),
            view.last.options
        )
        assertEquals("S/ 177.50", view.last.totalLabel)
        assertEquals(
            listOf(SummaryLine("Octubre 2026", "S/ 85.40"), SummaryLine("Noviembre 2026", "S/ 92.10")),
            view.last.summary
        )
        assertEquals(1, repository.requests)
    }

    @Test
    fun `with the balances shown by the host the options carry them`() {
        flow.start(balancesVisible = true)

        loaded()

        assertEquals(listOf("S/ 8,450.75", "S/ 2,300.00"), view.last.options.map { it.balanceLabel })
    }

    @Test
    fun `a hidden balance below the total still warns when its account is chosen`() {
        flow.start(balancesVisible = false)
        repository.respond = { Single.just(listOf(Samples.poca, Samples.gastos)) }
        loaded()

        presenter.onAccountSelected("ACC-004")

        assertTrue(view.last.insufficientFunds)
        assertNull(view.last.options.first().balanceLabel)
    }

    @Test
    fun `choosing an account enables continue`() {
        loaded()

        presenter.onAccountSelected("ACC-002")

        assertEquals("ACC-002", view.last.selectedId)
        assertTrue(view.last.canContinue)
        assertFalse(view.last.insufficientFunds)
    }

    @Test
    fun `a balance below the total warns but does not block`() {
        repository.respond = { Single.just(listOf(Samples.poca, Samples.gastos)) }
        loaded()

        presenter.onAccountSelected("ACC-004")

        assertTrue(view.last.insufficientFunds)
        assertTrue(view.last.canContinue)
        presenter.onAccountSelected("ACC-002")
        assertFalse(view.last.insufficientFunds)
    }

    @Test
    fun `a balance equal to the total does not warn`() {
        repository.respond = {
            Single.just(
                listOf(Samples.gastos.copy(availableBalance = com.hacybeyker.cartera.legacy.testing.pen("177.50")))
            )
        }
        loaded()

        presenter.onAccountSelected("ACC-002")

        assertFalse(view.last.insufficientFunds)
    }

    @Test
    fun `choosing the same account again or an unknown one changes nothing`() {
        loaded()
        presenter.onAccountSelected("ACC-002")
        val shown = view.states.size

        presenter.onAccountSelected("ACC-002")
        presenter.onAccountSelected("ACC-999")

        assertEquals(shown, view.states.size)
    }

    @Test
    fun `continuing keeps the account in the flow and opens the pin`() {
        loaded()
        presenter.onAccountSelected("ACC-002")

        presenter.onContinue()

        assertEquals(Samples.gastos, flow.account)
        assertEquals(listOf("showPin"), view.events)
    }

    @Test
    fun `continuing without an account does nothing`() {
        loaded()

        presenter.onContinue()

        assertNull(flow.account)
        assertEquals(emptyList<String>(), view.events)
    }

    @Test
    fun `no account in soles is an empty state`() {
        repository.respond = { Single.just(listOf(Samples.dolares)) }

        loaded()

        assertEquals(LoadPhase.EMPTY, view.last.phase)
        assertEquals(emptyList<AccountOption>(), view.last.options)
    }

    @Test
    fun `an error shows the dialog state and retry loads again dropping the choice`() {
        repository.respond = { Single.error(failure(LegacyError.Network)) }
        loaded()
        assertEquals(LoadPhase.FAILED, view.last.phase)
        assertEquals(LegacyError.Network, view.last.error)

        repository.respond = { Single.just(listOf(Samples.gastos)) }
        presenter.onRetry()
        settle()

        assertEquals(LoadPhase.CONTENT, view.last.phase)
        assertNull(view.last.error)
        assertEquals(2, repository.requests)
    }

    @Test
    fun `cancelling the error goes back`() {
        repository.respond = { Single.error(failure(LegacyError.Server)) }
        loaded()

        presenter.onCancel()

        assertEquals(listOf("goBack"), view.events)
    }

    @Test
    fun `an expired session closes the module`() {
        repository.respond = { Single.error(failure(LegacyError.SessionExpired)) }

        loaded()

        assertEquals(listOf("close"), view.events)
    }

    @Test
    fun `entering asks for the accounts once and coming back to the foreground asks for nothing`() {
        enter()
        assertEquals(1, repository.requests)

        returnToForeground()
        returnToForeground()

        assertEquals(1, repository.requests)
        assertEquals(LoadPhase.CONTENT, view.last.phase)
    }

    @Test
    fun `a view that is attached again after a rotation asks for nothing`() {
        enter()
        presenter.detach()

        enter()

        assertEquals(1, repository.requests)
    }

    @Test
    fun `with the resume load path entering asks twice and every return to the foreground asks once more`() {
        flags.accountResumeLoad = true

        enter()
        assertEquals(2, repository.requests)

        returnToForeground()
        assertEquals(3, repository.requests)
        returnToForeground()

        assertEquals(4, repository.requests)
    }

    @Test
    fun `with the resume load path a view that is attached again asks once more`() {
        flags.accountResumeLoad = true
        enter()
        presenter.detach()

        enter()

        assertEquals(3, repository.requests)
    }

    @Test
    fun `with the resume load path both requests of the entry are subscribed at once and each one is rendered`() {
        flags.accountResumeLoad = true
        val answers = pendingAnswers()

        enter()

        assertEquals(listOf(true, true), answers.map { it.hasObservers() })
        assertEquals(LoadPhase.LOADING, view.last.phase)
        answers[0].onSuccess(listOf(Samples.sueldo, Samples.gastos))
        settle()
        val afterFirst = view.last
        val rendered = view.states.size
        answers[1].onSuccess(listOf(Samples.sueldo, Samples.gastos))
        settle()

        assertEquals(LoadPhase.CONTENT, afterFirst.phase)
        assertEquals(afterFirst, view.last)
        assertEquals(rendered + 1, view.states.size)
    }

    @Test
    fun `with the resume load path the screen ends with the same state as without it`() {
        enter()
        val plain = view.last
        val other = RecordingAccountView()
        val resumed = AccountPresenter(
            LoadPayableAccountsUseCase(repository),
            flow,
            FakeLegacyFeatureFlags(accountResumeLoad = true),
            schedulers
        )

        resumed.attach(other)
        resumed.onResumed()
        settle()

        assertEquals(plain, other.last)
    }

    @Test
    fun `with the resume load path a return to the foreground keeps the content, the chosen account and its notice`() {
        flags.accountResumeLoad = true
        repository.respond = { Single.just(listOf(Samples.poca, Samples.gastos)) }
        enter()
        presenter.onAccountSelected("ACC-004")
        val answers = pendingAnswers()

        presenter.onResumed()
        settle()
        assertEquals(LoadPhase.CONTENT, view.last.phase)
        assertEquals("ACC-004", view.last.selectedId)
        answers.single().onSuccess(listOf(Samples.poca, Samples.gastos))
        settle()

        assertEquals(LoadPhase.CONTENT, view.last.phase)
        assertEquals("ACC-004", view.last.selectedId)
        assertTrue(view.last.insufficientFunds)
        assertTrue(view.last.canContinue)
    }

    @Test
    fun `with the resume load path the chosen account follows what the last answer offers`() {
        flags.accountResumeLoad = true
        repository.respond = { Single.just(listOf(Samples.poca, Samples.gastos)) }
        enter()
        presenter.onAccountSelected("ACC-004")

        val funded = Samples.poca.copy(availableBalance = Samples.gastos.availableBalance)
        repository.respond = { Single.just(listOf(funded)) }
        returnToForeground()
        assertEquals("ACC-004", view.last.selectedId)
        assertFalse(view.last.insufficientFunds)

        repository.respond = { Single.just(listOf(Samples.gastos)) }
        returnToForeground()

        assertNull(view.last.selectedId)
        assertFalse(view.last.insufficientFunds)
        assertFalse(view.last.canContinue)
    }

    @Test
    fun `with the resume load path a failed request shows the same error and retry loads again`() {
        flags.accountResumeLoad = true
        enter()
        repository.respond = { Single.error(failure(LegacyError.Network)) }

        returnToForeground()
        assertEquals(LoadPhase.FAILED, view.last.phase)
        assertEquals(LegacyError.Network, view.last.error)
        repository.respond = { Single.just(listOf(Samples.gastos)) }
        presenter.onRetry()
        settle()

        assertEquals(LoadPhase.CONTENT, view.last.phase)
        assertNull(view.last.error)
        assertEquals(4, repository.requests)
    }

    @Test
    fun `with the resume load path an answer that arrives after a failed one shows the content without the error`() {
        flags.accountResumeLoad = true
        val answers = pendingAnswers()
        enter()

        answers[0].onError(failure(LegacyError.Server))
        settle()
        assertEquals(LegacyError.Server, view.last.error)
        answers[1].onSuccess(listOf(Samples.gastos))
        settle()

        assertEquals(LoadPhase.CONTENT, view.last.phase)
        assertNull(view.last.error)
    }

    @Test
    fun `the load path is chosen at every resume`() {
        enter()
        flags.accountResumeLoad = true
        returnToForeground()
        flags.accountResumeLoad = false
        returnToForeground()

        assertEquals(2, repository.requests)
    }

    @Test
    fun `destroying the presenter drops every request in flight, with either path`() {
        val answers = pendingAnswers()
        enter()
        flags.accountResumeLoad = true
        returnToForeground()
        assertEquals(listOf(true, true), answers.map { it.hasObservers() })

        presenter.destroy()

        assertEquals(listOf(false, false), answers.map { it.hasObservers() })
    }
}
