package com.hacybeyker.cartera.legacy.customer

import com.hacybeyker.cartera.legacy.customer.domain.CustomerCodeNormalizer
import org.junit.Assert.assertEquals
import org.junit.Test

class CustomerCodeNormalizerTest {

    @Test
    fun `a code without separators stays as it was typed`() {
        assertEquals("100200", CustomerCodeNormalizer.normalize("100200"))
    }

    @Test
    fun `the spaces around and inside the code are removed`() {
        assertEquals("100200", CustomerCodeNormalizer.normalize("  100 200\t"))
        assertEquals("100200", CustomerCodeNormalizer.normalize("100 200 "))
    }

    @Test
    fun `the hyphens and dots that group the digits on a bill are removed`() {
        assertEquals("100200", CustomerCodeNormalizer.normalize("100-200"))
        assertEquals("100200", CustomerCodeNormalizer.normalize("100–200"))
        assertEquals("10020030", CustomerCodeNormalizer.normalize("10.020.030"))
    }

    @Test
    fun `digits of other scripts become ascii digits`() {
        assertEquals("100200", CustomerCodeNormalizer.normalize("１００２００"))
        assertEquals("100200", CustomerCodeNormalizer.normalize("١٠٠٢٠٠"))
        assertEquals("19", CustomerCodeNormalizer.normalize("𝟏𝟗"))
    }

    @Test
    fun `any other character is kept so the format of the biller rejects it`() {
        assertEquals("10020a", CustomerCodeNormalizer.normalize("10020a"))
        assertEquals("100_200", CustomerCodeNormalizer.normalize("100_200"))
        assertEquals("1😀2", CustomerCodeNormalizer.normalize("1😀2"))
    }

    @Test
    fun `nothing but separators is an empty code`() {
        assertEquals("", CustomerCodeNormalizer.normalize(""))
        assertEquals("", CustomerCodeNormalizer.normalize(" - . "))
    }
}
