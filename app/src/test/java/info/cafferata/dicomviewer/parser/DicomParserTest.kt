package info.cafferata.dicomviewer.parser

import info.cafferata.dicomviewer.model.DicomError
import info.cafferata.dicomviewer.model.PixelSpacing
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class DicomParserTest {
    private fun ByteArrayOutputStream.u16(v: Int) { write(v and 0xFF); write((v shr 8) and 0xFF) }

    private fun ByteArrayOutputStream.tag(group: Int, element: Int, vr: String, tekst: String, impliciet: Boolean = false) {
        val waarde = (if (tekst.length % 2 == 0) tekst else "$tekst ").toByteArray(Charsets.US_ASCII)
        u16(group); u16(element)
        if (impliciet) { u16(waarde.size); u16(0) } else { write(vr.toByteArray()); u16(waarde.size) }
        write(waarde)
    }

    private fun bestand(impliciet: Boolean = false, inhoud: ByteArrayOutputStream.() -> Unit): ByteArray =
        ByteArrayOutputStream().apply {
            write(ByteArray(128)); write("DICM".toByteArray())
            tag(0x0002, 0x0010, "UI", if (impliciet) "1.2.840.10008.1.2" else "1.2.840.10008.1.2.1")
            inhoud()
        }.toByteArray()

    private fun voorbeeld(impliciet: Boolean) = bestand(impliciet) {
        tag(0x0008, 0x0060, "CS", "CT", impliciet)
        tag(0x0008, 0x103E, "LO", "Thorax", impliciet)
        tag(0x0010, 0x0010, "PN", "Test^Persoon", impliciet)
        tag(0x0020, 0x000E, "UI", "1.2.3.4", impliciet)
        tag(0x0020, 0x0013, "IS", "7", impliciet)
    }

    @Test
    fun leestHeaderMetExplicieteEnImplicieteVr() {
        for (impliciet in listOf(false, true)) {
            val h = DicomParser.parseHeader(voorbeeld(impliciet))!!
            assertEquals("CT", h.modality)
            assertEquals("Thorax", h.seriesDescription)
            assertEquals("Test Persoon", h.patientName)
            assertEquals("1.2.3.4", h.seriesUid)
            assertEquals(7, h.instanceNumber)
        }
    }

    @Test
    fun weigertBestandenDieGeenDicomZijn() {
        for (data in listOf(ByteArray(0), ByteArray(132), ByteArray(500))) {
            assertNull(DicomParser.parseHeader(data))
            assertThrows(DicomError.NotDicom::class.java) { DicomParser.parse(data) }
        }
    }

    @Test
    fun meldtOntbrekendeAfmetingenEnPixeldata() {
        assertThrows(DicomError.BadDimensions::class.java) { DicomParser.parse(voorbeeld(false)) }
        val zonderPixels = bestand {
            for (element in listOf(0x0010, 0x0011)) {
                u16(0x0028); u16(element); write("US".toByteArray()); u16(2); u16(4)
            }
        }
        assertThrows(DicomError.MissingPixelData::class.java) { DicomParser.parse(zonderPixels) }
    }

    /** Een half gedownload bestand mag de app niet laten crashen. */
    @Test
    fun afgekapteHeaderGeeftGeenCrash() {
        val heel = voorbeeld(false)
        for (n in 133..heel.size) DicomParser.parseHeader(heel.copyOf(n))
    }

    @Test
    fun byteReaderLeestLittleEndianEnStoptAanHetEind() {
        val r = ByteReader(byteArrayOf(0x34, 0x12, -1, -1, -1, -1, 9))
        assertEquals(0x1234, r.readU16())
        assertEquals(0xFFFFFFFFL, r.readU32())
        assertNull(r.readU16())
        assertNull(r.readBytes(-1))
        r.skip(99)
        assertTrue(r.isAtEnd)
    }

    @Test
    fun vensterEnFramesUitRuweData() {
        val data = byteArrayOf(0xFE.toByte(), 0xFF.toByte(), 2, 0) // -2 en 2 (signed), 65534 en 2 (unsigned)
        assertEquals(Pair(0.0, 4.0), PixelRenderer.autoWindow(data, 16, isSigned = true, isColor = false))
        assertEquals(Pair(32768.0, 65532.0), PixelRenderer.autoWindow(data, 16, isSigned = false, isColor = false))
        val frames = PixelRenderer.sliceFrames(data, rows = 1, columns = 1, nFrames = 3, bits = 16)
        assertEquals(2, frames.size)
        assertArrayEquals(byteArrayOf(2, 0), frames[1])
    }

    @Test
    fun pixelafstand() {
        assertEquals(PixelSpacing(0.5, 0.25, false), PixelSpacing.lees("0.5\\0.25 ", false))
        assertEquals(PixelSpacing(0.5, 0.5, true), PixelSpacing.lees("0.5", true))
        assertNull(PixelSpacing.lees("0\\1", false))
        assertNull(PixelSpacing.lees("", false))
    }
}
