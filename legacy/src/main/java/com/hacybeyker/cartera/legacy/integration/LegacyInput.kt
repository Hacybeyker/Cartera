package com.hacybeyker.cartera.legacy.integration

/** Lo que quien aloja el módulo decide al abrirlo; vale para toda la visita. */
data class LegacyInput(
    /** Si el módulo muestra los saldos de las cuentas. Con `false` pinta una máscara en su lugar. */
    val balancesVisible: Boolean
)
