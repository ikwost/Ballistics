package com.eli.ballisticspec.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShotGroupDomainFactoryTest {

    @Test
    fun `createInitialGroup returns group with name A, first color, and empty impacts`() {
        val group = ShotGroupDomainFactory.createInitialGroup()
        assertEquals("A", group.name)
        assertEquals(ShotGroupDomainFactory.GROUP_COLORS[0], group.colorHex)
        assertNull(group.aimPoint)
        assertTrue(group.impacts.isEmpty())
        assertNotNull(group.id)
    }

    @Test
    fun `createNextGroup creates groups in sequential order up to 5 groups`() {
        val groupB = ShotGroupDomainFactory.createNextGroup(1)
        assertNotNull(groupB)
        assertEquals("B", groupB?.name)
        assertEquals(ShotGroupDomainFactory.GROUP_COLORS[1], groupB?.colorHex)

        val groupC = ShotGroupDomainFactory.createNextGroup(2)
        assertNotNull(groupC)
        assertEquals("C", groupC?.name)
        assertEquals(ShotGroupDomainFactory.GROUP_COLORS[2], groupC?.colorHex)

        val groupD = ShotGroupDomainFactory.createNextGroup(3)
        assertNotNull(groupD)
        assertEquals("D", groupD?.name)
        assertEquals(ShotGroupDomainFactory.GROUP_COLORS[3], groupD?.colorHex)

        val groupE = ShotGroupDomainFactory.createNextGroup(4)
        assertNotNull(groupE)
        assertEquals("E", groupE?.name)
        assertEquals(ShotGroupDomainFactory.GROUP_COLORS[4], groupE?.colorHex)
    }

    @Test
    fun `createNextGroup when count reaches max groups returns null`() {
        val groupOverflow = ShotGroupDomainFactory.createNextGroup(5)
        assertNull(groupOverflow)

        val groupOverflow6 = ShotGroupDomainFactory.createNextGroup(6)
        assertNull(groupOverflow6)
    }

    @Test
    fun `generateGroupLabel generates excel-style column letters correctly`() {
        assertEquals("A", ShotGroupDomainFactory.generateGroupLabel(0))
        assertEquals("B", ShotGroupDomainFactory.generateGroupLabel(1))
        assertEquals("Z", ShotGroupDomainFactory.generateGroupLabel(25))
        assertEquals("AA", ShotGroupDomainFactory.generateGroupLabel(26))
        assertEquals("AB", ShotGroupDomainFactory.generateGroupLabel(27))
    }
}
