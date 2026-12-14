package dev.animeruu.data.repo

import org.junit.Assert.assertEquals
import org.junit.Test

class PathEncodingTest {

    @Test fun encodesSpaceSlashAmpersandForPathSegment() {
        assertEquals("Slice%20of%20Life", encodeUrlSegment("Slice of Life"))
        assertEquals("a%20b%2Fc%26d", encodeUrlSegment("a b/c&d"))
        assertEquals("Sci-Fi", encodeUrlSegment("Sci-Fi"))
    }

    @Test fun usesUtf8WithoutApi33CharsetOverload() {
        assertEquals("%E6%97%A5%E6%9C%AC%E8%AA%9E", encodeUrlSegment("日本語"))
    }
}
